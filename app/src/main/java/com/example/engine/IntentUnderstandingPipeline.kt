package com.example.engine

import com.example.data.model.CoachLesson
import com.example.data.model.Mood
import com.example.data.model.ReplyLine
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Result of the Universal Text Cleaner applied to every incoming message
 * across Urdu script, Roman Urdu, English, and emojis.
 */
data class CleanedInput(
    val raw: String,
    val cleaned: String,
    val tokens: List<String>,
    val contentTokens: List<String>,
    val phoneticTokens: List<String>,
    val phoneticText: String,
    val emojis: List<String>,
    val isNegated: Boolean,
    val negationTerms: List<String>,
    val removedFillers: List<String>,
    val collapsedRepeats: Int,
    val transliteratedUrdu: Boolean
)

data class VocabEntry(
    val term: String,
    val normalized: String,
    val phonetic: String,
    val mood: Mood,
    val shardName: String,
    val isMultiWord: Boolean,
    val weight: Int // higher for explicit shard keywords & bucket triggers, lower for line tokens
)

data class IntentCandidate(
    val mood: Mood,
    val score: Int,
    val matchedTerms: List<String>,
    val phoneticHits: List<String>,
    val fuzzyHits: List<FuzzyKeywordHit>,
    val shardHint: String? = null
) {
    fun toCompactLabel(): String = "${mood.label}:$score"
}

data class PipelineAnalysis(
    val cleaned: CleanedInput,
    val detectedMood: Mood,
    val effectiveCategory: Mood,
    val confidence: Float,
    val isAmbiguous: Boolean,
    val isLowConfidence: Boolean,
    val negationFlippedFrom: Mood? = null,
    val topCandidates: List<IntentCandidate>,
    val matchedKeywords: List<String>,
    val fuzzyHits: List<FuzzyKeywordHit>,
    val clarificationQuestion: String? = null,
    val dynamicVocabSize: Int = 0,
    val traceNotes: List<String> = emptyList()
)

/**
 * Dynamic phonetic & fuzzy vocabulary index automatically built from EVERY keyword,
 * phrase, trigger, and content term across ALL loaded JSON shards (built-in + imported),
 * Coach lessons, and persona Q&A terms. Never hardcoded to a few words.
 */
class DynamicVocabularyIndex private constructor(
    val fingerprint: Int,
    val totalTerms: Int,
    val exactSingle: Map<String, List<VocabEntry>>,
    val phoneticSingle: Map<String, List<VocabEntry>>,
    val multiWordPhrases: List<VocabEntry>,
    val fuzzyCandidatesByLength: Map<Int, List<VocabEntry>>
) {
    companion object {
        private val stopWords = IntentUnderstandingPipeline.fillerWords

        fun computeFingerprint(
            bank: List<ReplyLine>,
            coachLessons: List<CoachLesson>
        ): Int {
            var h = bank.size * 31 + coachLessons.size
            if (bank.isNotEmpty()) {
                h = h * 31 + bank.first().normalizedHash.hashCode()
                h = h * 31 + bank.last().normalizedHash.hashCode()
                val step = (bank.size / 12).coerceAtLeast(1)
                var i = 0
                while (i < bank.size) {
                    val line = bank[i]
                    h = h * 31 + line.category.hashCode()
                    h = h * 31 + line.keywords.hashCode()
                    i += step
                }
            }
            return h
        }

        fun build(
            bank: List<ReplyLine>,
            baseBuckets: Map<Mood, List<String>>,
            coachLessons: List<CoachLesson> = emptyList()
        ): DynamicVocabularyIndex {
            val exactMap = HashMap<String, MutableList<VocabEntry>>()
            val phoneticMap = HashMap<String, MutableList<VocabEntry>>()
            val multiList = mutableListOf<VocabEntry>()
            val seenPairs = HashSet<String>()

            fun register(rawTerm: String, mood: Mood, shardName: String, weight: Int) {
                val clean = rawTerm.trim().lowercase()
                    .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                if (clean.length < 2) return
                val dedupeKey = "${mood.key}::$clean"
                if (!seenPairs.add(dedupeKey)) return

                val isPhrase = clean.contains(" ")
                val phon = IntentUnderstandingPipeline.phoneticPhrase(clean)
                val entry = VocabEntry(
                    term = rawTerm.trim().lowercase(),
                    normalized = clean,
                    phonetic = phon,
                    mood = mood,
                    shardName = shardName,
                    isMultiWord = isPhrase,
                    weight = weight
                )

                if (isPhrase) {
                    multiList.add(entry)
                } else {
                    if (clean in stopWords && weight < 10) return
                    exactMap.getOrPut(clean) { mutableListOf() }.add(entry)
                    if (phon.length >= 2) {
                        phoneticMap.getOrPut(phon) { mutableListOf() }.add(entry)
                    }
                }
            }

            // 1. Register base bilingual bucket triggers across all moods
            for ((mood, phrases) in baseBuckets) {
                for (phrase in phrases) {
                    register(phrase, mood, "core_buckets", if (phrase.contains(" ")) 18 else 14)
                }
            }

            // 2. Dynamically index EVERY keyword/trigger from ALL loaded JSON shards
            for (line in bank) {
                val mood = Mood.fromKey(line.category)
                if (mood == Mood.FALLBACK || mood == Mood.NEUTRAL) continue

                if (line.keywords.isNotBlank()) {
                    for (kw in line.keywords.split(",")) {
                        val trimmed = kw.trim()
                        if (trimmed.isNotEmpty()) {
                            val w = if (!line.isBuiltin) 16 else 13
                            register(trimmed, mood, line.shardName, if (trimmed.contains(" ")) w + 3 else w)
                        }
                    }
                }

                // For user-imported shards with sparse/missing keywords, lightly index distinctive words
                if (!line.isBuiltin && line.keywords.isBlank()) {
                    val tokens = line.text.lowercase()
                        .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
                        .split(" ")
                        .filter { it.length >= 5 && it !in stopWords }
                        .take(5)
                    for (tok in tokens) {
                        register(tok, mood, line.shardName, 7)
                    }
                }
            }

            // 3. Index Spoken English Coach lesson vocabulary gently
            for (lesson in coachLessons) {
                val target = lesson.targetPhrase.ifBlank { lesson.promptEn }
                val words = target.lowercase()
                    .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
                    .split(" ")
                    .filter { it.length >= 5 && it !in stopWords }
                    .take(3)
                for (w in words) {
                    register(w, Mood.COURAGE_MOTIVATION, "gentle_english_coach_v1", 6)
                }
            }

            // Build length buckets for fast bounded edit-distance lookup (len >= 4)
            val byLen = HashMap<Int, MutableList<VocabEntry>>()
            for ((token, entries) in exactMap) {
                if (token.length >= 4 && token !in stopWords) {
                    // Keep the highest-weight entry per (token, mood) to stay fast on 5,000+ line shards
                    val distinctMoods = entries.groupBy { it.mood }.mapValues { (_, list) -> list.maxBy { it.weight } }
                    byLen.getOrPut(token.length) { mutableListOf() }.addAll(distinctMoods.values)
                }
            }

            return DynamicVocabularyIndex(
                fingerprint = computeFingerprint(bank, coachLessons),
                totalTerms = seenPairs.size,
                exactSingle = exactMap,
                phoneticSingle = phoneticMap,
                multiWordPhrases = multiList,
                fuzzyCandidatesByLength = byLen
            )
        }
    }
}

/**
 * General, topic-independent Input Understanding & Intent Reconstruction Pipeline.
 * Applies identically across ALL topics and ALL loaded JSON shards:
 * 1) Universal Text Cleaner (Urdu script, Roman Urdu, English, emojis, repeats, punctuation)
 * 2) Dynamic Phonetic & Fuzzy Vocabulary Layer (auto-built from every shard)
 * 3) Order-Independent Bag-of-Concepts Scoring + Sentence-Level Negation/Polarity
 * 4) Multi-Turn Context Anchoring + Smart Context-Aware Clarification Fallback
 */
object IntentUnderstandingPipeline {

    // General filler / discourse particles ignored during bag-of-concepts scoring
    val fillerWords: Set<String> = setOf(
        "main", "mein", "me", "my", "mera", "meri", "mere", "mujh", "mujhe",
        "yaar", "yar", "bro", "dude", "bas", "bs", "thora", "thoda", "thori",
        "abhi", "abi", "aaj", "aj", "kal", "aur", "or", "to", "toh", "hi", "bhi",
        "ek", "aik", "ik", "sa", "si", "se", "sy", "ko", "ka", "ki", "ke", "ky",
        "hai", "hain", "hy", "hn", "hoon", "hun", "ho", "tha", "thi", "the",
        "a", "an", "is", "am", "are", "was", "were", "be", "been", "just",
        "very", "so", "really", "like", "that", "this", "it", "its", "of", "in",
        "on", "at", "for", "with", "about", "and", "but", "phir", "fir", "kuch",
        "kar", "kr", "raha", "rha", "rahi", "rhi", "rahe", "rhy", "gaya", "gya",
        "gayi", "gyi", "wala", "wali", "wale", "jis", "jo", "wo", "woh", "ye", "yeh"
    )

    // Sentence-level negation / polarity markers across English & Roman Urdu
    private val negationSingleTerms: Set<String> = setOf(
        "nahi", "nhi", "nahin", "nhe", "na", "not", "dont", "never",
        "cant", "wont", "isnt", "arent", "wasnt", "werent", "didnt", "doesnt",
        "mat", "nope", "neither", "nothing", "nobody", "none", "no"
    )

    private val negationPhrases: List<String> = listOf(
        "bilkul nahi", "koi nahi", "don t", "can t", "won t", "isn t",
        "didn t", "doesn t", "not at all", "never ever", "no longer"
    )

    // Negative/rest terms where negation ("can't sleep", "neend nahi") means distress/tiredness, NOT joy
    private val distressWhenNegatedTerms: Set<String> = setOf(
        "sleep", "neend", "so", "sone", "soona", "rest", "focus", "breathe",
        "calm", "relax", "eat", "khana", "bhook", "stop", "energy", "himmat", "hosla", "work"
    )

    // Basic Urdu (Arabic script) -> Roman Urdu transliteration for common tokens & chars
    private val urduWordMap: Map<String, String> = mapOf(
        "سلام" to "salam",
        "السلام" to "assalam",
        "شکریہ" to "shukriya",
        "خوش" to "khush",
        "اداس" to "udaas",
        "غصہ" to "gussa",
        "ناراض" to "naraz",
        "پریشان" to "pareshan",
        "تھکا" to "thaka",
        "تھکی" to "thaki",
        "نیند" to "neend",
        "بھوک" to "bhook",
        "دل" to "dil",
        "بھاری" to "bhari",
        "نہیں" to "nahi",
        "نہی" to "nahi",
        "ہاں" to "haan",
        "جی" to "ji",
        "کیوں" to "kyun",
        "کیا" to "kya",
        "اچھا" to "acha",
        "ٹھیک" to "theek",
        "محبت" to "mohabbat",
        "پیار" to "pyaar",
        "یاد" to "yaad",
        "بارش" to "barish",
        "چائے" to "chai",
        "بازار" to "bazaar",
        "حوصلہ" to "hosla",
        "ہمت" to "himmat",
        "فلسفہ" to "falsafa",
        "خدا" to "khuda",
        "حافظ" to "hafiz",
        "اللہ" to "allah",
        "مبارک" to "mubarak",
        "میں" to "main",
        "ہوں" to "hoon",
        "ہے" to "hai",
        "ہیں" to "hain",
        "بہت" to "bohot",
        "یار" to "yaar",
        "آج" to "aaj",
        "بس" to "bas",
        "معاف" to "maaf",
        "تنگ" to "tang"
    )

    private val urduCharMap: Map<Char, String> = mapOf(
        'ا' to "a", 'آ' to "a", 'ب' to "b", 'پ' to "p", 'ت' to "t", 'ٹ' to "t",
        'ث' to "s", 'ج' to "j", 'چ' to "ch", 'ح' to "h", 'خ' to "kh", 'د' to "d",
        'ڈ' to "d", 'ذ' to "z", 'ر' to "r", 'ڑ' to "r", 'ز' to "z", 'ژ' to "z",
        'س' to "s", 'ش' to "sh", 'ص' to "s", 'ض' to "z", 'ط' to "t", 'ظ' to "z",
        'ع' to "a", 'غ' to "gh", 'ف' to "f", 'ق' to "k", 'ک' to "k", 'گ' to "g",
        'ل' to "l", 'م' to "m", 'ن' to "n", 'ں' to "n", 'و' to "o", 'ہ' to "h",
        'ھ' to "h", 'ۃ' to "t", 'ء' to "", 'ی' to "i", 'ے' to "e", 'ئ' to "i"
    )

    private val emojiRegex = Regex("[\\p{So}\\p{Sk}]|[\\uD83C-\\uDBFF\\uDC00-\\uDFFF]+")
    private val repeatedLettersRegex = Regex("([a-z])\\1{2,}")
    private val nonWordRegex = Regex("[^\\p{L}\\p{N}\\s']")
    private val multiSpaceRegex = Regex("\\s+")

    /**
     * Step 1: Universal Text Cleaner applied identically to every user message.
     */
    fun cleanInput(raw: String): CleanedInput {
        val original = raw.trim()
        val emojis = emojiRegex.findAll(original).map { it.value }.toList()

        // 1. Transliterate Urdu/Arabic script tokens if present
        val hasUrduScript = original.any { it in '\u0600'..'\u06FF' }
        val scriptNormalized = if (hasUrduScript) transliterateUrdu(original) else original

        // 2. Lowercase, normalize contractions for negation ("don't" -> "dont"), strip stray punctuation
        val baseTrace = FuzzyMatcher.normalizeWithTrace(scriptNormalized)
        var working = baseTrace.normalized
            .replace("'", "")

        // Also rescue common contractions directly from original lowercase
        val contractionFixed = scriptNormalized.lowercase()
            .replace("don't", "dont")
            .replace("can't", "cant")
            .replace("won't", "wont")
            .replace("isn't", "isnt")
            .replace("aren't", "arent")
            .replace("didn't", "didnt")
            .replace("doesn't", "doesnt")
            .replace("wasn't", "wasnt")
            .replace("weren't", "werent")
        for (c in listOf("dont", "cant", "wont", "isnt", "arent", "didnt", "doesnt", "wasnt", "werent")) {
            if (contractionFixed.contains(c) && !working.contains(c)) {
                working = "$working $c".trim()
            }
        }

        // 3. Collapse stretched letters across ALL words ("goood" -> "good", "nhiii" -> "nhi", "soorry" -> "sorry")
        var collapsedRepeats = 0
        val destretched = repeatedLettersRegex.replace(working) { match ->
            collapsedRepeats++
            val ch = match.groupValues[1]
            // Preserve natural single vs double vowel intuitively: "ooo" -> "oo", "iii" -> "i", "aaa" -> "a"
            when (ch) {
                "o", "e" -> ch + ch
                else -> ch
            }
        }
        working = nonWordRegex.replace(destretched, " ")
        working = multiSpaceRegex.replace(working, " ").trim()

        // 4. Collapse duplicate consecutive words ("main main" -> "main", "very very" -> "very")
        val rawTokens = working.split(" ").filter { it.isNotBlank() }
        val dedupTokens = mutableListOf<String>()
        for (tok in rawTokens) {
            if (dedupTokens.lastOrNull() == tok) {
                collapsedRepeats++
            } else {
                dedupTokens.add(tok)
            }
        }

        val cleanedText = dedupTokens.joinToString(" ")
        val (isNegated, negationTerms) = detectNegation(dedupTokens, cleanedText, scriptNormalized.lowercase())

        val removedFillers = dedupTokens.filter { it in fillerWords && it !in negationSingleTerms }.distinct()
        val contentTokens = dedupTokens.filter { it !in fillerWords || it in negationSingleTerms }
            .ifEmpty { dedupTokens }

        val phoneticTokens = contentTokens.map { phoneticKey(it) }.filter { it.isNotEmpty() }
        val phoneticText = dedupTokens.map { phoneticKey(it) }.filter { it.isNotEmpty() }.joinToString(" ")

        return CleanedInput(
            raw = original,
            cleaned = cleanedText,
            tokens = dedupTokens,
            contentTokens = contentTokens,
            phoneticTokens = phoneticTokens,
            phoneticText = phoneticText,
            emojis = emojis,
            isNegated = isNegated,
            negationTerms = negationTerms,
            removedFillers = removedFillers,
            collapsedRepeats = collapsedRepeats,
            transliteratedUrdu = hasUrduScript
        )
    }

    /**
     * Step 2: General Roman Urdu phonetic normalizer.
     * Collapses interchangeable vowels (i/ee/y/ea -> i, u/oo -> u, aa/a -> a),
     * aspirated pairs (kh/k, gh/g, ph/f, bh/b, th/t, dh/d), and z/j, w/v, q/k.
     */
    fun phoneticKey(rawToken: String): String {
        val word = rawToken.trim().lowercase().replace(Regex("[^a-z0-9]"), "")
        if (word.isEmpty()) return ""
        if (word.length <= 2) return word

        var s = word
            // Aspirated & Roman Urdu digraph equivalents
            .replace("kh", "k")
            .replace("gh", "g")
            .replace("ph", "f")
            .replace("bh", "b")
            .replace("th", "t")
            .replace("dh", "d")
            .replace("zh", "j")
            .replace("ch", "c")
            .replace("sh", "s")
            // Interchangeable consonants
            .replace("q", "k")
            .replace("z", "j")
            .replace("w", "v")
            // Interchangeable vowel clusters
            .replace("ee", "i")
            .replace("ea", "i")
            .replace("ey", "i")
            .replace("ie", "i")
            .replace("oo", "u")
            .replace("ou", "u")
            .replace("aa", "a")
            .replace("au", "o")
            .replace("y", "i")

        // Collapse consecutive duplicate chars (e.g. "hussain" -> "husain", "goood" -> "gud")
        val sb = StringBuilder(s.length)
        var prev = '\u0000'
        for (ch in s) {
            if (ch != prev) {
                sb.append(ch)
                prev = ch
            }
        }
        return sb.toString()
    }

    fun phoneticPhrase(phrase: String): String {
        return phrase.trim().lowercase()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .joinToString(" ") { phoneticKey(it) }
    }

    private fun transliterateUrdu(input: String): String {
        val sb = StringBuilder()
        val parts = input.split(Regex("\\s+"))
        for (part in parts) {
            val cleanedPart = part.trim { !it.isLetterOrDigit() && it !in '\u0600'..'\u06FF' }
            val mapped = urduWordMap[cleanedPart]
            if (mapped != null) {
                sb.append(mapped).append(' ')
            } else if (part.any { it in '\u0600'..'\u06FF' }) {
                for (ch in part) {
                    val latin = urduCharMap[ch]
                    if (latin != null) sb.append(latin)
                    else if (ch !in '\u064B'..'\u065F') sb.append(ch) // drop harakaat diacritics
                }
                sb.append(' ')
            } else {
                sb.append(part).append(' ')
            }
        }
        return sb.toString().trim()
    }

    private fun detectNegation(tokens: List<String>, cleaned: String, rawLower: String): Pair<Boolean, List<String>> {
        val found = mutableListOf<String>()
        for (p in negationPhrases) {
            if (cleaned.contains(p) || rawLower.contains(p)) {
                found.add(p)
            }
        }
        for (t in tokens) {
            if (t in negationSingleTerms) {
                found.add(t)
            }
        }
        if (found.isEmpty()) return false to emptyList()

        // Discourse opener "nhi bas thak gaya" / "no just tired" is answering a prior question, NOT negating the clause
        val firstTok = tokens.firstOrNull()
        val secondTok = tokens.getOrNull(1)
        val isDiscourseNoOpener = found.size == 1 &&
            (firstTok == "nahi" || firstTok == "nhi" || firstTok == "no" || firstTok == "na") &&
            (secondTok == "bas" || secondTok == "just" || secondTok == "bs" || secondTok == "kuch") &&
            tokens.size >= 3
        if (isDiscourseNoOpener) return false to emptyList()

        return true to found.distinct()
    }

    /**
     * Step 3 & 4: Full Order-Independent Bag-of-Concepts Scoring + Negation Flip +
     * Multi-Turn Context Anchoring + Smart Clarification Fallback.
     */
    fun analyze(
        raw: String,
        vocabIndex: DynamicVocabularyIndex,
        emojiMoodMap: List<Pair<List<String>, Mood>>,
        recentMoods: List<Mood>,
        lastBotCategory: Mood,
        isFollowUpContext: Boolean = false
    ): PipelineAnalysis {
        val cleaned = cleanInput(raw)
        val notes = mutableListOf<String>()
        if (cleaned.transliteratedUrdu) notes.add("Urdu script transliterated")
        if (cleaned.collapsedRepeats > 0) notes.add("Collapsed ${cleaned.collapsedRepeats} repeat(s)")
        if (cleaned.removedFillers.isNotEmpty()) notes.add("Ignored fillers: ${cleaned.removedFillers.take(4).joinToString(",")}")

        // Emoji-only message fast path
        if (cleaned.cleaned.isEmpty()) {
            for ((emojis, mood) in emojiMoodMap) {
                if (emojis.any { raw.contains(it) }) {
                    val cand = IntentCandidate(mood, 30, listOf("emoji"), emptyList(), emptyList(), "emoji_map")
                    return PipelineAnalysis(
                        cleaned = cleaned,
                        detectedMood = mood,
                        effectiveCategory = mood,
                        confidence = 0.95f,
                        isAmbiguous = false,
                        isLowConfidence = false,
                        topCandidates = listOf(cand),
                        matchedKeywords = listOf("emoji"),
                        fuzzyHits = emptyList(),
                        dynamicVocabSize = vocabIndex.totalTerms,
                        traceNotes = notes + "Emoji-only match"
                    )
                }
            }
            return PipelineAnalysis(
                cleaned = cleaned,
                detectedMood = Mood.SHORT_EMOJI,
                effectiveCategory = Mood.SHORT_EMOJI,
                confidence = 0.5f,
                isAmbiguous = false,
                isLowConfidence = false,
                topCandidates = emptyList(),
                matchedKeywords = emptyList(),
                fuzzyHits = emptyList(),
                dynamicVocabSize = vocabIndex.totalTerms,
                traceNotes = notes
            )
        }

        val tokenSet = cleaned.tokens.toSet()
        val contentTokens = cleaned.contentTokens.filter { it.length >= 2 }
        val scores = HashMap<Mood, Int>()
        val termsByMood = HashMap<Mood, MutableSet<String>>()
        val phoneticByMood = HashMap<Mood, MutableSet<String>>()
        val fuzzyByMood = HashMap<Mood, MutableList<FuzzyKeywordHit>>()
        val shardHintByMood = HashMap<Mood, String>()

        fun addHit(
            mood: Mood,
            pts: Int,
            term: String,
            shard: String,
            isPhonetic: Boolean = false,
            fuzzy: FuzzyKeywordHit? = null
        ) {
            scores[mood] = (scores[mood] ?: 0) + pts
            termsByMood.getOrPut(mood) { mutableSetOf() }.add(term)
            if (isPhonetic) phoneticByMood.getOrPut(mood) { mutableSetOf() }.add(term)
            if (fuzzy != null) fuzzyByMood.getOrPut(mood) { mutableListOf() }.add(fuzzy)
            if (!shardHintByMood.containsKey(mood) && shard != "core_buckets") {
                shardHintByMood[mood] = shard
            }
        }

        // 3a. Multi-word phrase bag matching (allows words to be anywhere in sentence!)
        for (entry in vocabIndex.multiWordPhrases) {
            val phraseParts = entry.normalized.split(" ").filter { it.isNotBlank() }
            if (cleaned.cleaned.contains(entry.normalized)) {
                addHit(entry.mood, entry.weight, entry.term, entry.shardName)
            } else if (phraseParts.size >= 2 && phraseParts.all { p -> p in tokenSet || phoneticKey(p) in cleaned.phoneticTokens }) {
                // Order-independent bag match for rearranged phrases!
                addHit(entry.mood, (entry.weight * 0.85).toInt(), entry.term, entry.shardName, isPhonetic = true)
            }
        }

        // 3b. Single-token exact, dynamic phonetic, and bounded fuzzy matching across ALL shards
        for (token in contentTokens) {
            if (token in negationSingleTerms) continue
            val exactEntries = vocabIndex.exactSingle[token]
            if (!exactEntries.isNullOrEmpty()) {
                for (entry in exactEntries.groupBy { it.mood }.values.map { it.maxBy { e -> e.weight } }) {
                    addHit(entry.mood, entry.weight, entry.term, entry.shardName)
                }
                continue
            }

            // Dynamic phonetic key lookup (general Roman Urdu vowels + aspirated pairs + z/j)
            val pKey = phoneticKey(token)
            val phonEntries = if (pKey.length >= 3) vocabIndex.phoneticSingle[pKey] else null
            if (!phonEntries.isNullOrEmpty()) {
                for (entry in phonEntries.groupBy { it.mood }.values.map { it.maxBy { e -> e.weight } }) {
                    val pts = (entry.weight * 0.80).toInt().coerceAtLeast(8)
                    addHit(
                        entry.mood,
                        pts,
                        entry.term,
                        entry.shardName,
                        isPhonetic = true,
                        fuzzy = FuzzyKeywordHit(token, entry.term, entry.mood, 0.88, isExact = false)
                    )
                }
                continue
            }

            // Bounded edit-distance fuzzy match against length-bucketed dynamic vocabulary
            if (token.length >= 4) {
                val maxDist = if (token.length <= 5) 1 else 2
                val bestByMood = HashMap<Mood, Pair<VocabEntry, Double>>()
                for (len in (token.length - maxDist)..(token.length + maxDist)) {
                    val bucket = vocabIndex.fuzzyCandidatesByLength[len] ?: continue
                    for (candidate in bucket) {
                        val dist = FuzzyMatcher.levenshteinDistance(token, candidate.normalized)
                        if (dist <= maxDist) {
                            val maxL = max(token.length, candidate.normalized.length)
                            val sim = (maxL - dist).toDouble() / maxL.toDouble()
                            // Also try phonetic distance for heavier Roman Urdu spelling shifts
                            val pDist = FuzzyMatcher.levenshteinDistance(pKey, candidate.phonetic)
                            val pMax = max(pKey.length, candidate.phonetic.length).coerceAtLeast(1)
                            val pSim = (pMax - pDist).toDouble() / pMax.toDouble()
                            val bestSim = max(sim, pSim * 0.96)
                            if (bestSim >= 0.72) {
                                val prev = bestByMood[candidate.mood]
                                if (prev == null || bestSim > prev.second) {
                                    bestByMood[candidate.mood] = candidate to bestSim
                                }
                            }
                        }
                    }
                }
                for ((mood, pair) in bestByMood) {
                    val pts = (pair.second * pair.first.weight * 0.72).toInt().coerceAtLeast(6)
                    addHit(
                        mood,
                        pts,
                        pair.first.term,
                        pair.first.shardName,
                        isPhonetic = true,
                        fuzzy = FuzzyKeywordHit(token, pair.first.term, mood, pair.second, isExact = false)
                    )
                }
            }
        }

        // 3c. Emoji signal contributions
        for ((emojis, mood) in emojiMoodMap) {
            if (emojis.any { raw.contains(it) }) {
                addHit(mood, 9, "emoji", "emoji_map")
            }
        }

        // 3d. Sentence-level negation / polarity check
        var negationFlippedFrom: Mood? = null
        if (cleaned.isNegated) {
            val hasDistressNegated = contentTokens.any { it in distressWhenNegatedTerms }
            if (hasDistressNegated) {
                // e.g. "can't sleep" / "neend nahi aa rahi" -> keep/boost TIRED/COMFORT
                if ((scores[Mood.TIRED] ?: 0) > 0 || tokenSet.any { it == "sleep" || it == "neend" || it == "sone" }) {
                    addHit(Mood.TIRED, 8, "negated_rest", "polarity_rule")
                    notes.add("Negated rest signal kept as Tired/Comfort")
                }
            } else {
                val positiveMoods = listOf(Mood.HAPPY, Mood.CELEBRATION, Mood.ROMANTIC, Mood.COURAGE_MOTIVATION, Mood.JEALOUSY_TEASING)
                val topBeforeNeg = scores.maxByOrNull { it.value }
                if (topBeforeNeg != null && topBeforeNeg.key in positiveMoods) {
                    val flippedTarget = when (topBeforeNeg.key) {
                        Mood.HAPPY, Mood.CELEBRATION -> Mood.SAD
                        Mood.ROMANTIC, Mood.COURAGE_MOTIVATION, Mood.JEALOUSY_TEASING -> Mood.COMFORT
                        else -> Mood.COMFORT
                    }
                    negationFlippedFrom = topBeforeNeg.key
                    val shiftedScore = (topBeforeNeg.value * 0.95).toInt().coerceAtLeast(14)
                    scores[topBeforeNeg.key] = (topBeforeNeg.value / 4) // suppress opposite polarity strongly
                    addHit(flippedTarget, shiftedScore, "negated:${topBeforeNeg.key.key}", "polarity_rule")
                    notes.add("Negation flipped ${topBeforeNeg.key.label} → ${flippedTarget.label}")
                } else if (topBeforeNeg != null && topBeforeNeg.key in listOf(Mood.SAD, Mood.ANGRY, Mood.ANXIOUS)) {
                    // e.g., "I'm not angry" / "gussa nahi hoon" -> soften to COMFORT/NEUTRAL instead of firing anger comfort
                    scores[topBeforeNeg.key] = (topBeforeNeg.value / 3)
                    addHit(Mood.COMFORT, 12, "negated:${topBeforeNeg.key.key}", "polarity_rule")
                    notes.add("Negated ${topBeforeNeg.key.label} softened to Comfort")
                }
            }
        }

        // 3e. Multi-turn context anchor bonus for short/messy replies (never overwhelms clear topic shifts)
        val rawWordCount = cleaned.contentTokens.size
        val lastMood = recentMoods.lastOrNull()
        val hasDirectHit = (scores.maxOfOrNull { it.value } ?: 0) >= 13
        if (!hasDirectHit && (rawWordCount <= 4 || isFollowUpContext)) {
            if (lastMood != null && lastMood != Mood.NEUTRAL && lastMood != Mood.FALLBACK) {
                scores[lastMood] = (scores[lastMood] ?: 0) + 5
                notes.add("Context anchor +5 → ${lastMood.label}")
            }
            if (lastBotCategory != Mood.GREETING && lastBotCategory != Mood.FALLBACK && lastBotCategory != Mood.NEUTRAL && lastBotCategory != lastMood) {
                scores[lastBotCategory] = (scores[lastBotCategory] ?: 0) + 4
            }
        }

        val candidates = scores.entries
            .filter { it.value > 0 }
            .sortedByDescending { it.value }
            .take(4)
            .map { (mood, score) ->
                IntentCandidate(
                    mood = mood,
                    score = score,
                    matchedTerms = termsByMood[mood].orEmpty().toList(),
                    phoneticHits = phoneticByMood[mood].orEmpty().toList(),
                    fuzzyHits = fuzzyByMood[mood].orEmpty(),
                    shardHint = shardHintByMood[mood]
                )
            }

        val top1 = candidates.firstOrNull()
        val top2 = candidates.getOrNull(1)

        val confidence = when {
            top1 == null -> 0f
            top1.score >= 28 -> 0.96f
            top1.score >= 18 -> 0.85f
            top1.score >= 12 -> 0.72f
            top1.score >= 8 -> 0.52f
            else -> 0.25f
        }

        // Smart ambiguity check: only when top 2 unrelated topics are genuinely tied with weak evidence
        val bothSensitive = top1 != null && top2 != null &&
            top1.mood.isSensitiveLowMood && top2.mood.isSensitiveLowMood
        val isGenuineTie = top1 != null && top2 != null &&
            top1.mood != top2.mood &&
            !bothSensitive &&
            top1.score in 6..14 &&
            abs(top1.score - top2.score) <= 1 &&
            top1.matchedTerms.none { it.contains(" ") } &&
            negationFlippedFrom == null

        val hadHeavyRecentMood = recentMoods.takeLast(2).any { it.isSensitiveLowMood }
        val isShortAnchoredAfterHeavyMood = hadHeavyRecentMood && cleaned.contentTokens.size <= 2

        val isShortEmojiSymbol = raw.length <= 4 && raw.any { !it.isLetterOrDigit() && !it.isWhitespace() }
        val isLowConfidence = !isShortEmojiSymbol && !isShortAnchoredAfterHeavyMood && (
            top1 == null ||
                (top1.score <= 6 && cleaned.contentTokens.isNotEmpty() && cleaned.matchedNoStrongSignal(candidates))
            )

        val needsClarification = (isLowConfidence || isGenuineTie) &&
            cleaned.contentTokens.any { it.length >= 2 } &&
            !isShortEmojiSymbol &&
            !isShortAnchoredAfterHeavyMood

        val detectedMood = when {
            isShortAnchoredAfterHeavyMood && (top1 == null || top1.score <= 6) -> Mood.COMFORT
            top1 != null && (!isLowConfidence || top1.score >= 6) -> top1.mood
            isShortEmojiSymbol -> Mood.SHORT_EMOJI
            else -> Mood.NEUTRAL
        }

        val clarification = if (needsClarification) {
            buildSmartClarification(candidates, recentMoods, lastBotCategory, cleaned.isNegated)
        } else null

        if (clarification != null) {
            notes.add(if (isGenuineTie) "Ambiguous tie → smart clarification" else "Low confidence → smart clarification")
        }

        return PipelineAnalysis(
            cleaned = cleaned,
            detectedMood = detectedMood,
            effectiveCategory = detectedMood,
            confidence = confidence,
            isAmbiguous = isGenuineTie,
            isLowConfidence = isLowConfidence,
            negationFlippedFrom = negationFlippedFrom,
            topCandidates = candidates,
            matchedKeywords = top1?.matchedTerms.orEmpty(),
            fuzzyHits = top1?.fuzzyHits.orEmpty(),
            clarificationQuestion = clarification,
            dynamicVocabSize = vocabIndex.totalTerms,
            traceNotes = notes
        )
    }

    private fun CleanedInput.matchedNoStrongSignal(candidates: List<IntentCandidate>): Boolean {
        val top = candidates.firstOrNull() ?: return true
        return top.matchedTerms.isEmpty()
    }

    /**
     * Generates ONE natural, context-aware clarification question when confidence is
     * genuinely low or two topics are tightly tied — never firing an off-tone reply.
     */
    fun buildSmartClarification(
        topCandidates: List<IntentCandidate>,
        recentMoods: List<Mood>,
        lastBotCategory: Mood,
        isNegated: Boolean
    ): String {
        val sensitive = recentMoods.takeLast(2).any { it.isSensitiveLowMood }
        if (sensitive) {
            return "Thora sa aur khul ke batao — kya abhi dil heavy lag raha hai, ya kisi aur baat pe baat karni hai?"
        }

        if (topCandidates.size >= 2 && topCandidates[0].score > 0 && topCandidates[1].score > 0) {
            val first = topCandidates[0].mood.label.lowercase()
            val second = topCandidates[1].mood.label.lowercase()
            return "Wait, thora clear kar do — are you talking about $first vibes right now, or more about $second?"
        }

        if (isNegated) {
            return "Samjhi ke kuch theek ya pasand nahi laga — kis cheez ke baare mein keh rahe ho? Thora batao."
        }

        return when (lastBotCategory) {
            Mood.COURAGE_MOTIVATION -> "Thora aur batao — is this about your project/goal, or are we shifting to something else?"
            Mood.PHILOSOPHY_NOTES -> "Wait, are we still on that thought, or did a new idea pop into your head?"
            Mood.SLICE_OF_LIFE -> "Acha thora aur scene batao — who, where, or what happened next?"
            else -> "I want to make sure I catch your exact vibe — kis baat ke baare mein keh rahe ho? Give me one more line."
        }
    }
}
