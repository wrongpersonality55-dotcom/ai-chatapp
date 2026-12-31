package com.example.engine

import com.example.data.model.Mood
import kotlin.math.max
import kotlin.math.min

data class NormalizationTrace(
    val original: String,
    val normalized: String,
    val tokens: List<String>,
    val variantHits: List<Pair<String, String>> // raw -> canonical
)

data class FuzzyKeywordHit(
    val inputToken: String,
    val matchedKeyword: String,
    val mood: Mood,
    val similarity: Double,
    val isExact: Boolean
)

/**
 * Pure Kotlin Roman Urdu spelling variant normalizer + lightweight typo fuzzy matcher.
 * Zero external dependencies so it runs blazingly fast offline and in JVM tests.
 */
object FuzzyMatcher {

    // Multi-word slang / SMS abbreviations normalized before tokenization
    private val phraseReplacements: List<Pair<Regex, String>> = listOf(
        Regex("\\b(miss\\s+u|mis\\s+u|ms\\s+u|missu|misu|mising\\s+u|miss\\s+yu)\\b") to "miss you",
        Regex("\\b(love\\s+u|luv\\s+u|luvu|lov\\s+u|lysm)\\b") to "love you",
        Regex("\\b(how\\s+r\\s+u|how\\s+are\\s+u|hru|kesay\\s+ho|kese\\s+ho|kasy\\s+ho|kaisy\\s+ho)\\b") to "kaise ho",
        Regex("\\b(kya\\s+hal|kia\\s+haal|kia\\s+hal|kya\\s+hl|k\\s+haal)\\b") to "kya haal",
        Regex("\\b(kya\\s+kr\\s+rhy|kya\\s+kar\\s+rhy|kia\\s+kar\\s+rahe|kya\\s+kr\\s+rahe)\\b") to "kya kar rahe",
        Regex("\\b(kya\\s+chl\\s+rha|kia\\s+chal\\s+raha|kya\\s+chl\\s+raha)\\b") to "kya chal raha",
        Regex("\\b(allah\\s+hafiz|a\\.h|ahfz)\\b") to "allah hafiz",
        Regex("\\b(khuda\\s+hafiz|k\\.h)\\b") to "khuda hafiz",
        Regex("\\b(good\\s+night|gd\\s+night|gd\\s+nyt|gdn8|gn8)\\b") to "goodnight",
        Regex("\\b(good\\s+morning|gd\\s+morning|gd\\s+mrng|gmrng)\\b") to "good morning",
        Regex("\\b(cant\\s+sleep|can\\s+t\\s+sleep|nend\\s+nhi|neend\\s+nhi|nind\\s+nahi|nind\\s+nhi)\\b") to "neend nahi",
        Regex("\\b(thk\\s+gya|thak\\s+gya|thk\\s+gayi|thk\\s+gyi)\\b") to "thak gaya",
        Regex("\\b(yaad\\s+aa\\s+rhi|yad\\s+aa\\s+rahi|yad\\s+a\\s+rhi|yaad\\s+a\\s+rahi)\\b") to "yaad aa rahi",
        Regex("\\b(mood\\s+of|md\\s+off|mood\\s+offf+)\\b") to "mood off",
        Regex("\\b(sach\\s+me|sach\\s+m|sch\\s+mein|sachi\\s+m)\\b") to "sach mein",
        Regex("\\b(achha\\s+g|acha\\s+g|accha\\s+g|achaa\\s+ji)\\b") to "acha ji",
        Regex("\\b(bhool\\s+gye|bhul\\s+gaye|bhul\\s+gye)\\b") to "bhool gaye",
        Regex("\\b(kisi\\s+or|ksi\\s+aur|ksi\\s+or)\\b") to "kisi aur",
        Regex("\\b(subah\\s+bkhair|sbh\\s+bakhair)\\b") to "subah bakhair",
        Regex("\\b(dil\\s+tot|dil\\s+toota|dl\\s+toot)\\b") to "dil toot",
        Regex("\\b(bura\\s+dn|bra\\s+din)\\b") to "bura din",
        Regex("\\b(take\\s+cre|tc)\\b") to "take care",
        Regex("\\b(dil\\s+(?:bohat|bht|bahut)\\s+bhari|dil\\s+bhari|dl\\s+bhari)\\b") to "dil bhari",
        Regex("\\b(tang\\s+karti|tang\\s+karte|tang\\s+krte|tang\\s+krti)\\b") to "tang karti"
    )

    // Single-token Roman Urdu & texting spelling canonical map
    private val tokenVariants: Map<String, String> = mapOf(
        // Negation
        "nhi" to "nahi", "nahin" to "nahi", "nhe" to "nahi", "nhn" to "nahi", "ni" to "nahi", "nai" to "nahi", "nh" to "nahi",
        // Acha / follow-ups
        "accha" to "acha", "achaa" to "acha", "achha" to "acha", "achaww" to "acha", "achaaa" to "acha", "acha?" to "acha", "acha!" to "acha",
        "kia" to "kya", "kiya" to "kya", "kyaa" to "kya",
        "q" to "kyun", "kyu" to "kyun", "kyn" to "kyun", "kiun" to "kyun", "kyoon" to "kyun", "qyun" to "kyun", "kyun?" to "kyun",
        "sch" to "sach", "sachi" to "sach", "sacchi" to "sach", "sachhi" to "sach", "schi" to "sach",
        "phr" to "phir", "fir" to "phir", "phir?" to "phir",
        "mtlb" to "matlab", "mtlab" to "matlab",
        "rly" to "really", "rlly" to "really", "realy" to "really", "realli" to "really", "srsly" to "seriously", "seriosly" to "seriously",
        // Affirmation & intensifiers
        "han" to "haan", "hn" to "haan", "haa" to "haan", "haaan" to "haan", "hanji" to "haan",
        "bht" to "bohot", "bahut" to "bohot", "bhut" to "bohot", "bhot" to "bohot", "boht" to "bohot",
        "thk" to "theek", "thik" to "theek", "teek" to "theek",
        // Greetings & goodbyes
        "slam" to "salam", "slm" to "salam", "salaam" to "salam", "salamz" to "salam", "asalam" to "assalam", "aoa" to "assalam",
        "hlo" to "hello", "helo" to "hello", "heyy" to "hey", "heyyy" to "hey", "hii" to "hi", "hiii" to "hi",
        "gn" to "goodnight", "nyt" to "night", "n8" to "night", "gm" to "morning", "mrng" to "morning",
        "byee" to "bye", "byeee" to "bye", "bai" to "bye",
        // Emotions & Roman Urdu roots
        "udas" to "udaas", "udaass" to "udaas", "dkh" to "dukh",
        "gusa" to "gussa", "ghussa" to "gussa", "ghusa" to "gussa", "narz" to "naraz",
        "nind" to "neend", "nend" to "neend", "thka" to "thaka", "thki" to "thaki",
        "prshan" to "pareshan", "pereshan" to "pareshan", "preshan" to "pareshan", "fkr" to "fikr", "tnsn" to "tension",
        "yad" to "yaad", "pyar" to "pyaar", "piar" to "pyaar", "mhbt" to "mohabbat",
        "mbrk" to "mubarak", "mubrk" to "mubarak", "mubarik" to "mubarak", "congrts" to "congrats", "congratz" to "congrats",
        "khsh" to "khush", "shkr" to "shukar", "mza" to "maza", "zbardast" to "zabardast", "zbrdast" to "zabardast",
        "jln" to "jalan", "jelous" to "jealous", "jelus" to "jealous", "nkhr" to "nakhra", "nkhra" to "nakhra",
        "br" to "bore", "bor" to "bore", "borred" to "bored", "boryat" to "boriyat",
        "sry" to "sorry", "srry" to "sorry", "sori" to "sorry", "maf" to "maaf",
        "plz" to "please", "pls" to "please", "plss" to "please",
        "kesy" to "kaise", "kesay" to "kaise", "kese" to "kaise", "kasy" to "kaise",
        "kdhr" to "kidhar", "kdr" to "kidhar",
        "subh" to "subah", "sbah" to "subah", "shm" to "shaam", "sham" to "shaam", "rat" to "raat",
        "akla" to "akela", "akli" to "akeli",
        "sadnes" to "sadness", "angery" to "angry", "angri" to "angry", "hapyp" to "happy", "hapy" to "happy",
        "tiredness" to "tired", "tirred" to "tired", "tird" to "tired", "sleepyy" to "sleepy", "slpy" to "sleepy",
        "anxios" to "anxious", "anxius" to "anxious", "stresd" to "stressed", "stresed" to "stressed",
        "missin" to "missing", "missig" to "missing", "comfrt" to "comfort", "cmfrt" to "comfort",
        "lov" to "love", "luv" to "love", "lyf" to "life", "u" to "you", "ur" to "your",
        // v5 courage, philosophy & slice-of-life variants
        "himat" to "himmat", "hmt" to "himmat", "hausla" to "hosla", "hsl" to "hosla",
        "bazar" to "bazaar", "bzr" to "bazaar", "sfr" to "safar", "brish" to "barish", "baarish" to "barish",
        "flsfa" to "falsafa", "hkmt" to "hikmat", "socrate" to "socrates", "nietzche" to "nietzsche",
        "avitena" to "avicenna", "projct" to "project", "motiv" to "motivation", "discplin" to "discipline"
    )

    private val repeatedCharRegex = Regex("(.)\\1{2,}")
    private val stripPunctRegex = Regex("[^\\p{L}\\p{N}\\s]")
    private val multiSpaceRegex = Regex("\\s+")

    fun normalizeWithTrace(raw: String): NormalizationTrace {
        val original = raw.trim()
        val variants = mutableListOf<Pair<String, String>>()

        // 1. Lowercase + collapse elongated letters (achaaaa -> acha, goood -> good, nhiii -> nhi)
        var working = original.lowercase()
        working = repeatedCharRegex.replace(working) { match ->
            val ch = match.groupValues[1]
            // Preserve natural double oo/ee for English/Urdu words ("good", "sleep", "neend", "theek")
            when (ch) {
                "o", "e" -> ch + ch
                "a", "y", "i", "u" -> ch
                else -> ch + ch
            }
        }

        // 2. Replace punctuation with spaces while preserving word boundaries
        working = stripPunctRegex.replace(working, " ")
        working = multiSpaceRegex.replace(working, " ").trim()

        // 3. Apply multi-word phrase variant rules
        for ((regex, replacement) in phraseReplacements) {
            regex.find(working)?.let { hit ->
                val rawHit = hit.value
                if (rawHit != replacement) {
                    variants.add(rawHit to replacement)
                    working = working.replace(regex, replacement)
                }
            }
        }

        // 4. Tokenize & map single-token Roman Urdu / typo variants
        val rawTokens = working.split(" ").filter { it.isNotBlank() }
        val normalizedTokens = rawTokens.map { token ->
            val collapsed = repeatedCharRegex.replace(token, "$1$1")
            val direct = tokenVariants[token] ?: tokenVariants[collapsed]
            if (direct != null && direct != token) {
                variants.add(token to direct)
                direct
            } else {
                // Handle elongated double endings like "achaa" -> "acha"
                val singleEnd = if (collapsed.length >= 4 && collapsed.last() == collapsed[collapsed.length - 2]) {
                    val trimmedEnd = collapsed.dropLast(1)
                    tokenVariants[trimmedEnd] ?: trimmedEnd
                } else null
                if (singleEnd != null && singleEnd in tokenVariants.values && singleEnd != token) {
                    variants.add(token to singleEnd)
                    singleEnd
                } else {
                    collapsed
                }
            }
        }

        // 5. Collapse duplicate consecutive words ("main main" -> "main")
        val dedupedTokens = mutableListOf<String>()
        for (tok in normalizedTokens) {
            if (dedupedTokens.lastOrNull() != tok) {
                dedupedTokens.add(tok)
            }
        }

        val finalNormalized = multiSpaceRegex.replace(dedupedTokens.joinToString(" "), " ").trim()
        return NormalizationTrace(
            original = original,
            normalized = finalNormalized,
            tokens = dedupedTokens,
            variantHits = variants.distinct()
        )
    }

    fun phoneticKey(token: String): String = IntentUnderstandingPipeline.phoneticKey(token)

    /**
     * Normalized Levenshtein similarity in [0.0, 1.0].
     */
    fun similarity(a: String, b: String): Double {
        if (a == b) return 1.0
        val maxLen = max(a.length, b.length)
        if (maxLen == 0) return 1.0
        val dist = levenshteinDistance(a, b)
        return (maxLen - dist).toDouble() / maxLen.toDouble()
    }

    fun levenshteinDistance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length

        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)

        for (i in a.indices) {
            curr[0] = i + 1
            for (j in b.indices) {
                val cost = if (a[i] == b[j]) 0 else 1
                curr[j + 1] = min(
                    min(curr[j] + 1, prev[j + 1] + 1),
                    prev[j] + cost
                )
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }

    fun findBestFuzzyMatch(
        token: String,
        candidates: Iterable<String>,
        mood: Mood
    ): FuzzyKeywordHit? {
        if (token.length < 4) return null
        var best: FuzzyKeywordHit? = null
        val maxAllowedDist = if (token.length <= 5) 1 else 2

        for (kw in candidates) {
            if (kw.contains(" ") || kw.length < 4) continue
            if (kotlin.math.abs(token.length - kw.length) > maxAllowedDist) continue
            if (token == kw) {
                return FuzzyKeywordHit(token, kw, mood, 1.0, isExact = true)
            }
            val dist = levenshteinDistance(token, kw)
            if (dist <= maxAllowedDist) {
                val sim = (max(token.length, kw.length) - dist).toDouble() / max(token.length, kw.length).toDouble()
                if (sim >= 0.72 && (best == null || sim > best.similarity)) {
                    best = FuzzyKeywordHit(token, kw, mood, sim, isExact = false)
                }
            }
        }
        return best
    }
}
