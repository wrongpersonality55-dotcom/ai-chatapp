package com.example.engine

import com.example.data.bank.ShardJsonCodec
import com.example.data.model.ActiveScenarioState
import com.example.data.model.BondLevel
import com.example.data.model.CoachLesson
import com.example.data.model.CoachLevel
import com.example.data.model.ContextSnapshot
import com.example.data.model.IcebreakerField
import com.example.data.model.MatchDebugTrace
import com.example.data.model.MemoryExtractionHint
import com.example.data.model.MemorySlots
import com.example.data.model.Mood
import com.example.data.model.ReplyLine
import com.example.data.model.ScenarioId
import com.example.data.model.TimeOfDay
import kotlin.random.Random

data class EngineReply(
    val text: String,
    val bubbles: List<String>,
    val userReactionEmoji: String? = null,
    val detectedUserMood: Mood,
    val selectedCategory: Mood,
    val lineHash: String,
    val sourceShard: String,
    val nextScenario: ActiveScenarioState?,
    val updatedRecentMoods: List<Mood>,
    val isFollowUp: Boolean = false,
    val isScenarioReply: Boolean = false,
    val scenarioCompleted: Boolean = false,
    val scenarioExitedEarly: Boolean = false,
    val extractionHint: MemoryExtractionHint? = null,
    val bondPointsEarned: Int = 1,
    val isUnmatched: Boolean = false,
    val shouldAttachQuote: Boolean = false,
    val debugTrace: MatchDebugTrace? = null,
    // v7 Persona Q&A & Guided First-Contact profile updates
    val isPersonaQa: Boolean = false,
    val profileUpdateLabels: List<String> = emptyList(),
    val updatedMemory: MemorySlots? = null,
    val icebreakerSkipped: Boolean = false,
    val nextPendingIcebreaker: IcebreakerField? = null,
    // v7.2 Love + Gentle Spoken English Coach metadata
    val isCoachReply: Boolean = false,
    val coachPausedForMood: Boolean = false,
    val coachExited: Boolean = false,
    val coachCompletedAttempt: Boolean = false,
    val nextCoachLevel: CoachLevel? = null,
    val nextCoachLessonIndex: Int? = null,
    val nextCoachRetryTarget: String? = null,
    // v8 General Input Understanding Pipeline metadata for Unmatched / Review Vault
    val unmatchedCleaned: String = "",
    val unmatchedPhonetic: String = "",
    val unmatchedTopCandidates: String = ""
)

private data class MoodMatchResult(
    val mood: Mood,
    val bestScore: Int,
    val matchedKeywords: List<String>,
    val fuzzyHits: List<FuzzyKeywordHit>
)

private data class PickedLineResult(
    val line: ReplyLine,
    val score: Int,
    val poolSize: Int,
    val matchedKeywords: List<String>,
    val guardrailFiltered: Boolean = false
)

class ConversationEngine(
    private val scenarioEngine: ScenarioEngine = ScenarioEngine(),
    private val random: Random = Random.Default
) {
    private val maxMoodWindow = 3
    val maxNoRepeatWindow = 150
    private var cachedVocabIndex: DynamicVocabularyIndex? = null

    private fun getOrBuildVocabIndex(
        bank: List<ReplyLine>,
        coachLessons: List<CoachLesson>
    ): DynamicVocabularyIndex {
        val fp = DynamicVocabularyIndex.computeFingerprint(bank, coachLessons)
        val existing = cachedVocabIndex
        if (existing != null && existing.fingerprint == fp) return existing
        return DynamicVocabularyIndex.build(bank, keywordBuckets, coachLessons).also {
            cachedVocabIndex = it
        }
    }

    // Short follow-up phrases across English & Roman Urdu (matched AFTER variant normalization)
    private val followUpPhrases = setOf(
        "why", "kyun", "kyn", "kiun", "q", "kyu",
        "sach", "sachi", "sacchi", "really", "fr", "seriously",
        "acha", "accha", "acha ji", "acha suno", "suno", "oh", "oh really", "wait",
        "phir", "aur", "or", "then", "phir kya", "phir kya hua", "kya hua", "uske baad",
        "what", "kya", "matlab", "means", "how", "kaise", "kesay", "kese",
        "hm", "hmm", "hmmm", "huh", "haan", "right", "na", "naa"
    )

    // Bilingual keyword dictionaries for mood & intent detection
    private val keywordBuckets: Map<Mood, List<String>> = mapOf(
        Mood.GREETING to listOf(
            "hi", "hey", "hello", "salam", "assalam", "yo", "sup", "good morning",
            "good afternoon", "good evening", "morning", "subah", "kya haal", "kaise ho",
            "how are you", "kidhar", "kahan ho", "subah bakhair"
        ),
        Mood.GOODBYE to listOf(
            "bye", "goodbye", "goodnight", "night", "allah hafiz", "khuda hafiz",
            "see you", "ttyl", "gtg", "chalta", "chalti", "ja raha", "ja rahi", "so raha",
            "so rahi", "going to sleep", "take care", "alvida", "baad mein", "later"
        ),
        Mood.CELEBRATION to listOf(
            "congrats", "congratulations", "mubarak", "won", "passed", "promoted", "got the job",
            "celebrate", "party", "finally did it", "yay", "woohoo", "nailed it", "jeet",
            "success", "birthday", "bday", "happy birthday", "anniversary", "eid", "big news"
        ),
        Mood.COMFORT to listOf(
            "hug", "comfort", "hold me", "reassure", "stay", "don't leave", "dont leave",
            "rough day", "hard day", "need support", "tasalli", "dilaasa", "saath raho",
            "paas raho", "bura din", "mushkil", "feel safe", "overwhelmed"
        ),
        Mood.JEALOUSY_TEASING to listOf(
            "jealous", "jalan", "nakhra", "tease", "masti", "who else", "kis se", "kisi aur",
            "other friend", "busy with someone", "ignore", "ignoring", "bhool gaye",
            "attitude", "drama", "flirt", "cute", "roast", "handsome", "pretty", "smartass"
        ),
        Mood.RANDOM_CHECKIN to listOf(
            "wyd", "what you doing", "kya kar rahe", "kya chal raha", "kya scene", "bore",
            "bored", "boriyat", "free ho", "talk to me", "tell me something", "kuch sunao",
            "entertain", "check in", "kuch naya", "random"
        ),
        Mood.SAD to listOf(
            "sad", "sadness", "cry", "crying", "tears", "lonely", "alone", "hurt", "broken", "empty",
            "udaas", "dukh", "ronay", "rona", "akela", "akeli", "dil toot", "dil bhari", "bhari",
            "bohat bhari", "heavy heart", "mood off",
            "down", "depressed", "low", "missing home", "nobody cares", "koi nahi"
        ),
        Mood.ANGRY to listOf(
            "angry", "mad", "furious", "pissed", "annoyed", "frustrated", "hate", "irritated",
            "irritating", "gussa", "naraz", "bakwas", "dimag kharab", "pagal", "ugh", "argh",
            "tang karti", "tang kar", "pareshan karti", "sick of", "fed up", "unfair", "worst"
        ),
        Mood.TIRED to listOf(
            "tired", "exhausted", "sleepy", "drained", "burnout", "burned out", "thaka",
            "thak gaya", "thak gayi", "neend", "soona", "sone", "headache", "sar dard",
            "long day", "no energy", "zero energy", "heavy eyes", "yawn"
        ),
        Mood.ANXIOUS to listOf(
            "anxious", "anxiety", "nervous", "scared", "worried", "panic", "stress", "stressed",
            "overthinking", "tension", "pareshan", "dar", "ghabra", "fikr", "soch raha",
            "soch rahi", "can't breathe", "cant focus", "pressure", "exam", "deadline"
        ),
        Mood.ROMANTIC to listOf(
            "love", "love you", "miss you", "missing", "missing you", "pyaar", "mohabbat", "yaad",
            "yaad aa rahi", "dil", "heart", "sweet", "adore", "favorite person", "fav", "mine",
            "jaanu", "jaan", "baby", "dear", "special", "cuddle", "warm"
        ),
        Mood.HAPPY to listOf(
            "happy", "great", "awesome", "amazing", "excited", "smiling", "smile", "khush",
            "maza", "zabardast", "shukar", "alhamdulillah", "good mood", "best day", "fun",
            "haha", "hehe", "lol", "lmao", "rofl", "nice", "lovely"
        ),
        Mood.COURAGE_MOTIVATION to listOf(
            "courage", "motivation", "motivate", "discipline", "project", "ship", "build",
            "stuck", "quit", "give up", "procrastinate", "focus", "grind", "coding", "study",
            "goal", "hustle", "himmat", "hosla", "mehnat", "kaam", "consistency", "brave", "push me", "start"
        ),
        Mood.PHILOSOPHY_NOTES to listOf(
            "philosophy", "philosopher", "socrates", "nietzsche", "ibn sina", "avicenna",
            "marcus aurelius", "stoic", "stoicism", "rumi", "epictetus", "aristotle",
            "ghazali", "al ghazali", "amor fati", "meaning of life", "purpose", "wisdom",
            "falsafa", "hikmat", "thought experiment", "deep thought", "existential"
        ),
        Mood.SLICE_OF_LIFE to listOf(
            "market", "bazaar", "street", "travel", "train", "bus", "journey", "safar",
            "rain", "drizzle", "barish", "weather", "mausam", "bakery", "bookstore",
            "cafe", "dhaba", "chai stall", "sonder", "stranger", "city", "walk", "sunset",
            "khushboo", "slice of life", "road trip", "ajeeb", "baat dekhi", "dekhi wahan",
            "dekha wahan", "waqia", "kissa"
        )
    )

    private val emojiMoodMap: List<Pair<List<String>, Mood>> = listOf(
        listOf("😢", "😭", "💔", "🥺", "😞", "😔") to Mood.SAD,
        listOf("😡", "🤬", "😤", "😠", "💢", "😒") to Mood.ANGRY,
        listOf("😴", "🥱", "😪", "🫠") to Mood.TIRED,
        listOf("😰", "😨", "😟", "😬", "😣") to Mood.ANXIOUS,
        listOf("❤️", "🧡", "💕", "💖", "💗", "🥰", "😘", "🤗") to Mood.ROMANTIC,
        listOf("🎉", "🥳", "🎊", "🏆", "👏", "✨", "🥂") to Mood.CELEBRATION,
        listOf("😏", "😉", "🤭", "😜", "🤪", "👀", "🔥") to Mood.JEALOUSY_TEASING,
        listOf("😂", "🤣", "😄", "😁", "😊", "🤩", "😎") to Mood.HAPPY,
        listOf("👋", "🙋", "🙏") to Mood.GREETING,
        listOf("🌙", "💤", "🌃") to Mood.GOODBYE,
        listOf("💪", "🧱", "🚀", "🎯") to Mood.COURAGE_MOTIVATION,
        listOf("🦉", "📜", "💭", "🏛️") to Mood.PHILOSOPHY_NOTES,
        listOf("🚂", "🌧️", "☕", "🗺️", "🌆") to Mood.SLICE_OF_LIFE
    )

    fun generateReply(
        userText: String,
        bank: List<ReplyLine>,
        context: ContextSnapshot,
        memory: MemorySlots,
        recentHashes: List<String>,
        bondPoints: Int = 0,
        forceAllowSplit: Boolean? = null,
        pendingIcebreaker: IcebreakerField? = null,
        icebreakerAllowed: Boolean = false,
        coachModeEnabled: Boolean = false,
        coachLevel: CoachLevel = CoachLevel.GREETINGS_SURVIVAL,
        coachLessonIndex: Int = 0,
        coachRetryTarget: String = "",
        coachLessons: List<CoachLesson> = emptyList()
    ): EngineReply {
        val raw = userText.trim()
        val trace = FuzzyMatcher.normalizeWithTrace(raw)
        val normalized = trace.normalized
        val timeOfDay = context.effectiveTimeOfDay
        val bondLevel = BondLevel.fromPoints(bondPoints)
        val extractionHint = detectMemoryHint(raw, memory)
        val variantStrings = trace.variantHits.map { "${it.first} → ${it.second}" }

        // 1. Handle active mini scenario thread if running
        val activeScenario = context.activeScenario
        if (activeScenario != null) {
            val step = scenarioEngine.advance(activeScenario, raw, normalized, memory, timeOfDay)
            val updatedMoods = pushMood(context.recentMoods, step.mood)
            val reaction = pickUserReaction(raw, normalized, step.mood, probability = 0.5f)
            val bubbles = splitIntoBubbles(step.replyText, allowRandomSplit = forceAllowSplit ?: false)
            val hash = "scenario_${activeScenario.scenarioId.name}_t${activeScenario.turn}_${ShardJsonCodec.computeHash(step.replyText, step.mood.key)}"
            val debug = MatchDebugTrace(
                originalInput = raw,
                normalizedInput = normalized,
                variantExpansions = variantStrings,
                ruleType = "Scenario (${activeScenario.scenarioId.title} T${activeScenario.turn})",
                matchedMood = step.mood,
                selectedCategory = step.mood,
                matchScore = 100,
                matchedKeywords = emptyList(),
                fuzzyHits = emptyList(),
                timeOfDayUsed = timeOfDay,
                bondLevelUsed = bondLevel.level,
                moodGuardApplied = false,
                candidatePoolSize = 1,
                winningLine = step.replyText,
                winningShard = "scenario:${activeScenario.scenarioId.title}",
                bubblesPreview = bubbles,
                reactionPreview = reaction
            )
            return EngineReply(
                text = step.replyText,
                bubbles = bubbles,
                userReactionEmoji = reaction,
                detectedUserMood = step.mood,
                selectedCategory = step.mood,
                lineHash = hash,
                sourceShard = "scenario:${activeScenario.scenarioId.title}",
                nextScenario = step.nextState,
                updatedRecentMoods = updatedMoods,
                isScenarioReply = true,
                scenarioCompleted = step.didComplete,
                scenarioExitedEarly = step.didExitEarly,
                extractionHint = extractionHint,
                bondPointsEarned = if (step.didComplete) 4 else 2,
                debugTrace = debug
            )
        }

        // 1a. v7.2 Love + Gentle Spoken English Coach Mode (off by default during venting/anger)
        var coachPausedForSensitiveMood = false
        if (coachModeEnabled && activeScenario == null) {
            val earlyMood = detectMoodWithTrace(raw, trace).mood
            val coachOutcome = EnglishCoachEngine.processCoachTurn(
                rawInput = raw,
                normalized = normalized,
                detectedMood = earlyMood,
                recentMoods = context.recentMoods,
                level = coachLevel,
                lessonIndex = coachLessonIndex,
                retryTarget = coachRetryTarget,
                lessons = coachLessons
            )
            when {
                coachOutcome.pausedForMood -> {
                    // Never correct grammar while the user is hurting/venting/angry — switch to comfort!
                    coachPausedForSensitiveMood = true
                }
                coachOutcome.exitedCoach -> {
                    val debug = MatchDebugTrace(
                        originalInput = raw,
                        normalizedInput = normalized,
                        variantExpansions = variantStrings,
                        ruleType = "Coach Mode Exited (Normal Chat)",
                        matchedMood = Mood.NEUTRAL,
                        selectedCategory = Mood.COMFORT,
                        matchScore = 100,
                        matchedKeywords = listOf(normalized),
                        fuzzyHits = emptyList(),
                        timeOfDayUsed = timeOfDay,
                        bondLevelUsed = bondLevel.level,
                        moodGuardApplied = false,
                        candidatePoolSize = 1,
                        winningLine = coachOutcome.replyText,
                        winningShard = "gentle_english_coach_v1",
                        bubblesPreview = coachOutcome.bubbles,
                        reactionPreview = "🧡"
                    )
                    return EngineReply(
                        text = coachOutcome.replyText,
                        bubbles = coachOutcome.bubbles,
                        userReactionEmoji = "🧡",
                        detectedUserMood = Mood.NEUTRAL,
                        selectedCategory = Mood.COMFORT,
                        lineHash = "coach_exit_${ShardJsonCodec.computeHash(coachOutcome.replyText, "coach")}",
                        sourceShard = "gentle_english_coach_v1",
                        nextScenario = null,
                        updatedRecentMoods = context.recentMoods,
                        bondPointsEarned = 1,
                        isCoachReply = true,
                        coachExited = true,
                        nextCoachLevel = coachLevel,
                        nextCoachLessonIndex = coachLessonIndex,
                        nextCoachRetryTarget = "",
                        debugTrace = debug
                    )
                }
                else -> {
                    val ruleLabel = if (coachOutcome.isCorrection) {
                        "Coach Soft Correction (${coachLevel.shortLabel})"
                    } else {
                        "Coach Praise & Next Lesson (${coachOutcome.nextLevel.shortLabel})"
                    }
                    val debug = MatchDebugTrace(
                        originalInput = raw,
                        normalizedInput = normalized,
                        variantExpansions = variantStrings,
                        ruleType = ruleLabel,
                        matchedMood = Mood.COURAGE_MOTIVATION,
                        selectedCategory = Mood.COURAGE_MOTIVATION,
                        matchScore = 100,
                        matchedKeywords = listOfNotNull(coachOutcome.naturalAlternative),
                        fuzzyHits = emptyList(),
                        timeOfDayUsed = timeOfDay,
                        bondLevelUsed = bondLevel.level,
                        moodGuardApplied = false,
                        candidatePoolSize = 1,
                        winningLine = coachOutcome.replyText,
                        winningShard = "gentle_english_coach_v1",
                        bubblesPreview = coachOutcome.bubbles,
                        reactionPreview = "🧡"
                    )
                    // Never penalize bond or streak on mistakes — effort always counts!
                    return EngineReply(
                        text = coachOutcome.replyText,
                        bubbles = coachOutcome.bubbles,
                        userReactionEmoji = if (coachOutcome.completedAttempt) "🧡" else null,
                        detectedUserMood = Mood.COURAGE_MOTIVATION,
                        selectedCategory = Mood.COURAGE_MOTIVATION,
                        lineHash = "coach_${coachLevel.name}_${coachLessonIndex}_${ShardJsonCodec.computeHash(coachOutcome.replyText, "coach")}",
                        sourceShard = "gentle_english_coach_v1",
                        nextScenario = null,
                        updatedRecentMoods = pushMood(context.recentMoods, Mood.HAPPY),
                        bondPointsEarned = if (coachOutcome.completedAttempt) 2 else 1,
                        isCoachReply = true,
                        coachCompletedAttempt = coachOutcome.completedAttempt,
                        nextCoachLevel = coachOutcome.nextLevel,
                        nextCoachLessonIndex = coachOutcome.nextLessonIndex,
                        nextCoachRetryTarget = coachOutcome.nextRetryTarget,
                        shouldAttachQuote = coachOutcome.isCorrection,
                        debugTrace = debug
                    )
                }
            }
        }

        // 1b. v7 Skippable Guided Icebreaker exit phrase
        if (icebreakerAllowed && pendingIcebreaker != null && PersonaQaAndIcebreakerEngine.isSkipPhrase(normalized)) {
            val skipReply = "No worries, we can skip the intro anytime. Talk to me about whatever's on your mind."
            val debug = MatchDebugTrace(
                originalInput = raw,
                normalizedInput = normalized,
                variantExpansions = variantStrings,
                ruleType = "Icebreaker Skipped",
                matchedMood = Mood.NEUTRAL,
                selectedCategory = Mood.COMFORT,
                matchScore = 100,
                matchedKeywords = listOf(normalized),
                fuzzyHits = emptyList(),
                timeOfDayUsed = timeOfDay,
                bondLevelUsed = bondLevel.level,
                moodGuardApplied = false,
                candidatePoolSize = 1,
                winningLine = skipReply,
                winningShard = "icebreaker_v7",
                bubblesPreview = listOf(skipReply),
                reactionPreview = null
            )
            return EngineReply(
                text = skipReply,
                bubbles = listOf(skipReply),
                detectedUserMood = Mood.NEUTRAL,
                selectedCategory = Mood.COMFORT,
                lineHash = "icebreaker_skip_${ShardJsonCodec.computeHash(skipReply, "comfort")}",
                sourceShard = "icebreaker_v7",
                nextScenario = null,
                updatedRecentMoods = context.recentMoods,
                icebreakerSkipped = true,
                nextPendingIcebreaker = null,
                bondPointsEarned = 1,
                debugTrace = debug
            )
        }

        // 1c. v7 Locked Persona Q&A (deterministic, non-contradictory + reciprocal profile follow-up)
        val personaQuestion = PersonaQaAndIcebreakerEngine.detectPersonaQuestion(raw, normalized)
        if (personaQuestion != null) {
            val sensitiveNow = ToneGuardrails.isSensitiveContext(
                context.recentMoods.lastOrNull() ?: Mood.NEUTRAL,
                context.recentMoods
            )
            val qa = PersonaQaAndIcebreakerEngine.answerPersonaQuestion(
                type = personaQuestion,
                memory = memory,
                sensitiveContext = sensitiveNow
            )
            val guardrail = ToneGuardrails.sanitizeReply(
                text = qa.fullText,
                category = Mood.RANDOM_CHECKIN,
                userMood = Mood.NEUTRAL,
                recentMoods = context.recentMoods
            )
            val bubbles = splitIntoBubbles(guardrail.text, allowRandomSplit = forceAllowSplit ?: (qa.reciprocalFollowUp != null))
            val debug = MatchDebugTrace(
                originalInput = raw,
                normalizedInput = normalized,
                variantExpansions = variantStrings,
                ruleType = personaQuestion.label,
                matchedMood = Mood.RANDOM_CHECKIN,
                selectedCategory = Mood.RANDOM_CHECKIN,
                matchScore = 100,
                matchedKeywords = listOf(personaQuestion.name.lowercase()),
                fuzzyHits = emptyList(),
                timeOfDayUsed = timeOfDay,
                bondLevelUsed = bondLevel.level,
                moodGuardApplied = guardrail.applied,
                candidatePoolSize = 1,
                winningLine = guardrail.text,
                winningShard = "persona_qa_v7",
                bubblesPreview = bubbles,
                reactionPreview = null,
                toneGuardrailNotes = guardrail.notes
            )
            return EngineReply(
                text = guardrail.text,
                bubbles = bubbles,
                detectedUserMood = Mood.RANDOM_CHECKIN,
                selectedCategory = Mood.RANDOM_CHECKIN,
                lineHash = "persona_qa_${personaQuestion.name.lowercase()}",
                sourceShard = "persona_qa_v7",
                nextScenario = null,
                updatedRecentMoods = context.recentMoods,
                bondPointsEarned = 2,
                isPersonaQa = true,
                nextPendingIcebreaker = pendingIcebreaker,
                debugTrace = debug
            )
        }

        // 1d. v7 Guided First-Contact Profile extraction & mid-chat corrections
        val profileExtract = PersonaQaAndIcebreakerEngine.extractProfileUpdate(
            raw = raw,
            normalized = normalized,
            currentMemory = memory,
            pendingField = if (icebreakerAllowed) pendingIcebreaker else null
        )
        val effectiveMemory = profileExtract.updatedMemory
        val nextFieldAfterProfile = when {
            !icebreakerAllowed -> pendingIcebreaker
            profileExtract.answeredPendingField -> PersonaQaAndIcebreakerEngine.nextMissingField(effectiveMemory, afterField = pendingIcebreaker)
            else -> if (pendingIcebreaker != null && pendingIcebreaker.valueFrom(effectiveMemory).isNotBlank()) {
                PersonaQaAndIcebreakerEngine.nextMissingField(effectiveMemory, afterField = pendingIcebreaker)
            } else pendingIcebreaker
        }
        if (profileExtract.hasChanges) {
            val previewMood = detectMoodWithTrace(raw, trace).mood
            val isExplicitShortProfileOnly = profileExtract.answeredPendingField ||
                (previewMood == Mood.NEUTRAL || previewMood == Mood.SHORT_EMOJI || previewMood == Mood.GREETING)
            if (isExplicitShortProfileOnly) {
                val sensitiveNow = ToneGuardrails.isSensitiveContext(previewMood, context.recentMoods)
                val confirmText = PersonaQaAndIcebreakerEngine.buildProfileConfirmationReply(
                    changedLabels = profileExtract.changedLabels,
                    nextField = if (icebreakerAllowed) nextFieldAfterProfile else null,
                    sensitiveContext = sensitiveNow
                )
                val bubbles = splitIntoBubbles(confirmText, allowRandomSplit = forceAllowSplit ?: false)
                val debug = MatchDebugTrace(
                    originalInput = raw,
                    normalizedInput = normalized,
                    variantExpansions = variantStrings,
                    ruleType = "Profile Memory Update (${profileExtract.changedLabels.joinToString(", ")})",
                    matchedMood = Mood.HAPPY,
                    selectedCategory = Mood.RANDOM_CHECKIN,
                    matchScore = 98,
                    matchedKeywords = profileExtract.changedLabels,
                    fuzzyHits = emptyList(),
                    timeOfDayUsed = timeOfDay,
                    bondLevelUsed = bondLevel.level,
                    moodGuardApplied = false,
                    candidatePoolSize = 1,
                    winningLine = confirmText,
                    winningShard = "profile_memory_v7",
                    bubblesPreview = bubbles,
                    reactionPreview = "🧡"
                )
                return EngineReply(
                    text = confirmText,
                    bubbles = bubbles,
                    userReactionEmoji = "🧡",
                    detectedUserMood = Mood.HAPPY,
                    selectedCategory = Mood.RANDOM_CHECKIN,
                    lineHash = "profile_update_${ShardJsonCodec.computeHash(confirmText, "profile")}",
                    sourceShard = "profile_memory_v7",
                    nextScenario = null,
                    updatedRecentMoods = pushMood(context.recentMoods, Mood.HAPPY),
                    bondPointsEarned = 2,
                    profileUpdateLabels = profileExtract.changedLabels,
                    updatedMemory = effectiveMemory,
                    nextPendingIcebreaker = if (icebreakerAllowed) nextFieldAfterProfile else pendingIcebreaker,
                    debugTrace = debug
                )
            }
        }

        // 2. Check for short context-aware follow-ups (now handles "q", "kyu", "achaa", "rly", "sch"!)
        val followUp = isShortFollowUp(raw, normalized)
        if (followUp && context.lastBotText.isNotBlank()) {
            val targetMood = context.recentMoods.lastOrNull() ?: context.lastBotCategory
            val followUpLine = buildContextFollowUp(
                normalized = normalized,
                lastBotCategory = context.lastBotCategory,
                lastUserMood = targetMood,
                timeOfDay = timeOfDay,
                memory = memory,
                bank = bank,
                recentHashes = recentHashes
            )
            val rawFollowText = applyBondWarmth(
                weaveMemory(followUpLine.text, memory, forceSkipName = false, isSensitive = targetMood.isSensitiveLowMood),
                bondLevel,
                Mood.FOLLOW_UP,
                targetMood.isSensitiveLowMood
            )
            val guardrail = ToneGuardrails.sanitizeReply(
                text = rawFollowText,
                category = context.lastBotCategory,
                userMood = targetMood,
                recentMoods = context.recentMoods
            )
            val finalText = guardrail.text
            val bubbles = splitIntoBubbles(finalText, allowRandomSplit = forceAllowSplit ?: (random.nextFloat() < 0.35f))
            val reaction = if (ToneGuardrails.isPlayfulReactionBlocked(targetMood, context.recentMoods)) {
                pickUserReaction(raw, normalized, targetMood, probability = 0.25f)?.takeIf { it != "😂" && it != "🔥" && it != "🎉" }
            } else {
                pickUserReaction(raw, normalized, targetMood, probability = 0.28f)
            }
            val updatedMoods = pushMood(context.recentMoods, targetMood)
            val debug = MatchDebugTrace(
                originalInput = raw,
                normalizedInput = normalized,
                variantExpansions = variantStrings,
                ruleType = "Context Follow-Up (prev: ${context.lastBotCategory.label})",
                matchedMood = targetMood,
                selectedCategory = Mood.FOLLOW_UP,
                matchScore = 90,
                matchedKeywords = listOf(normalized),
                fuzzyHits = emptyList(),
                timeOfDayUsed = timeOfDay,
                bondLevelUsed = bondLevel.level,
                moodGuardApplied = guardrail.applied,
                candidatePoolSize = bank.count { it.category == Mood.FOLLOW_UP.key } + 3,
                winningLine = finalText,
                winningShard = followUpLine.shardName,
                bubblesPreview = bubbles,
                reactionPreview = reaction,
                toneGuardrailNotes = guardrail.notes
            )
            return EngineReply(
                text = finalText,
                bubbles = bubbles,
                userReactionEmoji = reaction,
                detectedUserMood = targetMood,
                selectedCategory = Mood.FOLLOW_UP,
                lineHash = followUpLine.normalizedHash,
                sourceShard = followUpLine.shardName,
                nextScenario = null,
                updatedRecentMoods = updatedMoods,
                isFollowUp = true,
                extractionHint = extractionHint,
                bondPointsEarned = 2,
                isUnmatched = false,
                shouldAttachQuote = true,
                debugTrace = debug
            )
        }

        // 3. General Input Understanding & Intent Reconstruction Pipeline (across ALL topics & shards)
        val vocabIndex = getOrBuildVocabIndex(bank, coachLessons)
        val pipeline = IntentUnderstandingPipeline.analyze(
            raw = raw,
            vocabIndex = vocabIndex,
            emojiMoodMap = emojiMoodMap,
            recentMoods = context.recentMoods,
            lastBotCategory = context.lastBotCategory,
            isFollowUpContext = followUp
        )
        val topCandidatesSummary = pipeline.topCandidates.map { it.toCompactLabel() }
        val topCandidatesCsv = topCandidatesSummary.joinToString(", ")
        val rawDetectedMood = pipeline.detectedMood
        val moodMatch = MoodMatchResult(
            mood = pipeline.detectedMood,
            bestScore = pipeline.topCandidates.firstOrNull()?.score ?: 0,
            matchedKeywords = pipeline.matchedKeywords,
            fuzzyHits = pipeline.fuzzyHits
        )

        // 4. Check if the message naturally triggers a mini conversation scenario
        val organicScenario = scenarioEngine.detectOrganicStart(normalized, timeOfDay)
        if (organicScenario != null && rawDetectedMood != Mood.GOODBYE && pipeline.negationFlippedFrom == null) {
            val started = scenarioEngine.startScenario(organicScenario, memory, timeOfDay)
            val updatedMoods = pushMood(context.recentMoods, started.mood)
            val reaction = pickUserReaction(raw, normalized, started.mood, probability = 0.65f)
            val bubbles = splitIntoBubbles(started.replyText, allowRandomSplit = forceAllowSplit ?: false)
            val hash = "scenario_${organicScenario.name}_start_${ShardJsonCodec.computeHash(started.replyText, started.mood.key)}"
            val debug = MatchDebugTrace(
                originalInput = raw,
                normalizedInput = normalized,
                variantExpansions = variantStrings,
                ruleType = "Organic Scenario Trigger",
                matchedMood = rawDetectedMood,
                selectedCategory = started.mood,
                matchScore = 95,
                matchedKeywords = moodMatch.matchedKeywords,
                fuzzyHits = moodMatch.fuzzyHits.map { "${it.inputToken}≈${it.matchedKeyword} (${(it.similarity * 100).toInt()}%)" },
                timeOfDayUsed = timeOfDay,
                bondLevelUsed = bondLevel.level,
                moodGuardApplied = false,
                candidatePoolSize = 1,
                winningLine = started.replyText,
                winningShard = "scenario:${organicScenario.title}",
                bubblesPreview = bubbles,
                reactionPreview = reaction,
                phoneticInput = pipeline.cleaned.phoneticText,
                negationDetected = pipeline.cleaned.isNegated,
                topCandidatesSummary = topCandidatesSummary,
                clarificationTriggered = false,
                dynamicVocabSize = pipeline.dynamicVocabSize
            )
            return EngineReply(
                text = started.replyText,
                bubbles = bubbles,
                userReactionEmoji = reaction,
                detectedUserMood = rawDetectedMood,
                selectedCategory = started.mood,
                lineHash = hash,
                sourceShard = "scenario:${organicScenario.title}",
                nextScenario = started.nextState,
                updatedRecentMoods = updatedMoods,
                isScenarioReply = true,
                extractionHint = extractionHint,
                bondPointsEarned = 2,
                debugTrace = debug
            )
        }

        // 4b. Smart context-aware clarification fallback when genuinely low confidence or ambiguous tie
        if (pipeline.clarificationQuestion != null) {
            val clarifyText = pipeline.clarificationQuestion
            val sensitiveNow = ToneGuardrails.isSensitiveContext(rawDetectedMood, context.recentMoods)
            val guardrail = ToneGuardrails.sanitizeReply(
                text = clarifyText,
                category = Mood.COMFORT,
                userMood = if (sensitiveNow) Mood.SAD else Mood.NEUTRAL,
                recentMoods = context.recentMoods
            )
            val finalClarify = guardrail.text
            val bubbles = listOf(finalClarify)
            val ruleLabel = if (pipeline.isAmbiguous) "Smart Clarification (Ambiguous Tie)" else "Smart Clarification (Low Confidence)"
            val debug = MatchDebugTrace(
                originalInput = raw,
                normalizedInput = pipeline.cleaned.cleaned.ifBlank { normalized },
                variantExpansions = variantStrings,
                ruleType = ruleLabel,
                matchedMood = rawDetectedMood,
                selectedCategory = Mood.FALLBACK,
                matchScore = moodMatch.bestScore,
                matchedKeywords = moodMatch.matchedKeywords,
                fuzzyHits = moodMatch.fuzzyHits.map { "${it.inputToken}≈${it.matchedKeyword} (${(it.similarity * 100).toInt()}%)" },
                timeOfDayUsed = timeOfDay,
                bondLevelUsed = bondLevel.level,
                moodGuardApplied = guardrail.applied,
                candidatePoolSize = 1,
                winningLine = finalClarify,
                winningShard = "smart_clarification_v8",
                bubblesPreview = bubbles,
                reactionPreview = null,
                toneGuardrailNotes = (pipeline.traceNotes + guardrail.notes).distinct(),
                phoneticInput = pipeline.cleaned.phoneticText,
                negationDetected = pipeline.cleaned.isNegated,
                topCandidatesSummary = topCandidatesSummary,
                clarificationTriggered = true,
                dynamicVocabSize = pipeline.dynamicVocabSize
            )
            return EngineReply(
                text = finalClarify,
                bubbles = bubbles,
                userReactionEmoji = null,
                detectedUserMood = rawDetectedMood,
                selectedCategory = Mood.FALLBACK,
                lineHash = "clarify_${ShardJsonCodec.computeHash(finalClarify, "fallback")}",
                sourceShard = "smart_clarification_v8",
                nextScenario = null,
                updatedRecentMoods = context.recentMoods,
                extractionHint = extractionHint,
                bondPointsEarned = 1,
                isUnmatched = true,
                shouldAttachQuote = true,
                debugTrace = debug,
                profileUpdateLabels = profileExtract.changedLabels,
                updatedMemory = if (profileExtract.hasChanges) effectiveMemory else null,
                nextPendingIcebreaker = if (icebreakerAllowed) nextFieldAfterProfile else pendingIcebreaker,
                coachPausedForMood = coachPausedForSensitiveMood,
                unmatchedCleaned = pipeline.cleaned.cleaned.ifBlank { normalized },
                unmatchedPhonetic = pipeline.cleaned.phoneticText,
                unmatchedTopCandidates = topCandidatesCsv
            )
        }

        // 5. Mood & Tone Guardrails (anti-mismatch rules)
        val sensitiveNow = ToneGuardrails.isSensitiveContext(rawDetectedMood, context.recentMoods)
        val guardedCategory = applyMoodCompatibilityGuard(rawDetectedMood, context.recentMoods)
        val guardApplied = guardedCategory != rawDetectedMood

        val picked = pickBestLine(
            targetCategory = guardedCategory,
            trace = trace,
            timeOfDay = timeOfDay,
            bank = bank,
            recentHashes = recentHashes,
            avoidCheerful = sensitiveNow && rawDetectedMood != Mood.CELEBRATION,
            phoneticTokens = pipeline.cleaned.phoneticTokens.toSet(),
            extraCleanedTokens = pipeline.cleaned.contentTokens.toSet()
        )

        val polishedRaw = applyTimeAndMoodPolish(
            baseText = picked.line.text,
            category = guardedCategory,
            userMood = rawDetectedMood,
            recentMoods = context.recentMoods,
            timeOfDay = timeOfDay,
            memory = memory,
            bondLevel = bondLevel
        )

        val guardrail = ToneGuardrails.sanitizeReply(
            text = polishedRaw,
            category = Mood.fromKey(picked.line.category),
            userMood = rawDetectedMood,
            recentMoods = context.recentMoods,
            filteredPoolApplied = picked.guardrailFiltered
        )
        val polished = guardrail.text

        val allowSplit = forceAllowSplit ?: (random.nextFloat() < 0.36f && !sensitiveNow)
        val bubbles = splitIntoBubbles(polished, allowRandomSplit = allowSplit)
        val reaction = if (ToneGuardrails.isPlayfulReactionBlocked(rawDetectedMood, context.recentMoods)) {
            pickUserReaction(raw, normalized, rawDetectedMood, probability = 0.35f)
                ?.takeIf { it != "😂" && it != "🔥" && it != "🎉" }
        } else {
            pickUserReaction(raw, normalized, rawDetectedMood, probability = 0.55f)
        }
        val nextMoods = pushMood(context.recentMoods, rawDetectedMood)

        val ruleType = when {
            pipeline.negationFlippedFrom != null -> "Negation Flip (${pipeline.negationFlippedFrom.label} → ${rawDetectedMood.label})"
            guardApplied -> "Mood Consistency Guard → ${guardedCategory.label}"
            moodMatch.fuzzyHits.any { !it.isExact } -> "Dynamic Phonetic / Fuzzy Match"
            moodMatch.matchedKeywords.isNotEmpty() -> "Bag-of-Concepts Match"
            rawDetectedMood == Mood.SHORT_EMOJI -> "Emoji / Short-Phrase Rule"
            rawDetectedMood == Mood.NEUTRAL -> "Neutral / Fallback Bank"
            else -> "Category Bank Match"
        }

        val debug = MatchDebugTrace(
            originalInput = raw,
            normalizedInput = pipeline.cleaned.cleaned.ifBlank { normalized },
            variantExpansions = variantStrings,
            ruleType = ruleType,
            matchedMood = rawDetectedMood,
            selectedCategory = Mood.fromKey(picked.line.category),
            matchScore = moodMatch.bestScore + picked.score,
            matchedKeywords = (moodMatch.matchedKeywords + picked.matchedKeywords).distinct(),
            fuzzyHits = moodMatch.fuzzyHits.filter { !it.isExact }
                .map { "${it.inputToken}≈${it.matchedKeyword} (${(it.similarity * 100).toInt()}%)" },
            timeOfDayUsed = timeOfDay,
            bondLevelUsed = bondLevel.level,
            moodGuardApplied = guardApplied || guardrail.applied,
            candidatePoolSize = picked.poolSize,
            winningLine = polished,
            winningShard = picked.line.shardName,
            bubblesPreview = bubbles,
            reactionPreview = reaction,
            toneGuardrailNotes = (pipeline.traceNotes + guardrail.notes).distinct(),
            phoneticInput = pipeline.cleaned.phoneticText,
            negationDetected = pipeline.cleaned.isNegated,
            topCandidatesSummary = topCandidatesSummary,
            clarificationTriggered = false,
            dynamicVocabSize = pipeline.dynamicVocabSize
        )

        val isUnmatched = !guardApplied &&
            moodMatch.matchedKeywords.isEmpty() &&
            moodMatch.fuzzyHits.isEmpty() &&
            rawDetectedMood == Mood.NEUTRAL

        val shouldQuote = guardedCategory == Mood.JEALOUSY_TEASING ||
            guardedCategory == Mood.COMFORT ||
            guardedCategory == Mood.ANGRY ||
            (rawDetectedMood == Mood.SAD && random.nextFloat() < 0.7f)

        return EngineReply(
            text = polished,
            bubbles = bubbles,
            userReactionEmoji = reaction,
            detectedUserMood = rawDetectedMood,
            selectedCategory = Mood.fromKey(picked.line.category),
            lineHash = picked.line.normalizedHash,
            sourceShard = picked.line.shardName,
            nextScenario = null,
            updatedRecentMoods = nextMoods,
            extractionHint = extractionHint,
            bondPointsEarned = if (raw.length >= 12) 2 else 1,
            isUnmatched = isUnmatched,
            shouldAttachQuote = shouldQuote,
            debugTrace = debug,
            profileUpdateLabels = profileExtract.changedLabels,
            updatedMemory = if (profileExtract.hasChanges) effectiveMemory else null,
            nextPendingIcebreaker = if (icebreakerAllowed) nextFieldAfterProfile else pendingIcebreaker,
            coachPausedForMood = coachPausedForSensitiveMood,
            unmatchedCleaned = if (isUnmatched) pipeline.cleaned.cleaned.ifBlank { normalized } else "",
            unmatchedPhonetic = if (isUnmatched) pipeline.cleaned.phoneticText else "",
            unmatchedTopCandidates = if (isUnmatched) topCandidatesCsv else ""
        )
    }

    /**
     * Pure offline matcher debugger for Line Studio. Never modifies chat history or memory.
     */
    fun debugMatch(
        testPhrase: String,
        bank: List<ReplyLine>,
        context: ContextSnapshot,
        memory: MemorySlots,
        recentHashes: List<String>,
        bondPoints: Int
    ): MatchDebugTrace {
        return generateReply(
            userText = testPhrase,
            bank = bank,
            context = context.copy(activeScenario = null),
            memory = memory,
            recentHashes = recentHashes,
            bondPoints = bondPoints,
            forceAllowSplit = true
        ).debugTrace!!
    }

    fun startScenarioDirectly(
        scenarioId: ScenarioId,
        memory: MemorySlots,
        context: ContextSnapshot
    ): EngineReply {
        val started = scenarioEngine.startScenario(scenarioId, memory, context.effectiveTimeOfDay)
        val updatedMoods = pushMood(context.recentMoods, started.mood)
        val hash = "scenario_${scenarioId.name}_manual_${System.currentTimeMillis()}"
        return EngineReply(
            text = started.replyText,
            bubbles = listOf(started.replyText),
            userReactionEmoji = null,
            detectedUserMood = started.mood,
            selectedCategory = started.mood,
            lineHash = hash,
            sourceShard = "scenario:${scenarioId.title}",
            nextScenario = started.nextState,
            updatedRecentMoods = updatedMoods,
            isScenarioReply = true,
            bondPointsEarned = 1
        )
    }

    /**
     * Context-aware Return Check-In greeting based on elapsed gap, daily streak, and last mood.
     */
    fun buildReturnCheckIn(
        elapsedMillis: Long,
        lastMood: Mood,
        dailyStreak: Int,
        timeOfDay: TimeOfDay,
        memory: MemorySlots,
        bondPoints: Int
    ): String {
        val hours = elapsedMillis / (1000L * 60L * 60L)
        val days = hours / 24L
        val nameTag = memory.preferredCallName.takeIf { it.isNotBlank() }?.let { ", $it" } ?: ""
        val bondLevel = BondLevel.fromPoints(bondPoints)

        val timePhrase = when {
            days >= 3 -> "Whoa, it's been $days days$nameTag — missed your vibe around here."
            days in 1..2 -> "Hey$nameTag, welcome back! Feels nice hearing from you again after yesterday."
            hours >= 5 -> "Hey$nameTag — been a few hours. Hope the rest of your ${timeOfDay.label.lowercase()} went gently."
            else -> "Back already$nameTag? Good to see you again."
        }

        val moodFollowUp = when (lastMood) {
            Mood.SAD, Mood.ANXIOUS -> "Last time things felt a little heavy — feeling any lighter now?"
            Mood.ANGRY -> "Hope you got some space to cool down after last time."
            Mood.TIRED -> "Did you actually get some proper rest since we last talked?"
            Mood.CELEBRATION -> "Still riding that win from last time? 🎉"
            Mood.ROMANTIC -> "Keeping that warm energy going today. 🧡"
            else -> when (timeOfDay) {
                TimeOfDay.MORNING -> "Hope today starts smooth (maybe with some ${memory.favoriteDrink.ifBlank { "chai" }}). ☀️"
                TimeOfDay.LATE_NIGHT -> "Up late again? Slow pace tonight, okay. 🌙"
                else -> "Kya scene hai right now?"
            }
        }

        val streakTag = if (dailyStreak >= 2) " (Day $dailyStreak streak 🔥)" else ""
        val warmth = if (bondLevel.level >= 4) " Glad we kept this little corner going." else ""
        return "$timePhrase $moodFollowUp$warmth$streakTag".trim()
    }

    /**
     * Occasionally splits replies into 2 short WhatsApp-style bubbles.
     * Supports explicit `||` delimiter in imported JSON shards too!
     */
    fun splitIntoBubbles(rawReply: String, allowRandomSplit: Boolean): List<String> {
        val text = rawReply.trim()
        if (text.isEmpty()) return emptyList()

        // Explicit multi-bubble separator supported for creator shards
        if (text.contains("||")) {
            val parts = text.split("||").map { it.trim() }.filter { it.isNotEmpty() }.take(3)
            if (parts.size >= 2) return parts
        }

        if (!allowRandomSplit || text.length < 56) return listOf(text)

        // Split cleanly at first natural sentence boundary if both halves stay meaningful
        val boundaryRegex = Regex("(?<=[.!?])\\s+(?=[A-Z0-9(\"'\\p{So}])")
        val match = boundaryRegex.find(text) ?: return listOf(text)
        val first = text.substring(0, match.range.first + 1).trim()
        val second = text.substring(match.range.last + 1).trim()

        return if (first.length >= 16 && second.length >= 14) {
            listOf(first, second)
        } else {
            listOf(text)
        }
    }

    /**
     * Picks an understated emoji reaction badge for certain user messages.
     */
    fun pickUserReaction(raw: String, normalized: String, mood: Mood, probability: Float): String? {
        // Guaranteed lightweight reaction for super clear emotional/playful signals
        val guaranteed = when {
            raw.contains("❤️") || raw.contains("🧡") || normalized.contains("love you") || normalized.contains("miss you") -> "❤️"
            raw.contains("😂") || raw.contains("🤣") || normalized.contains("lmao") || normalized.contains("rofl") -> "😂"
            raw.contains("😭") || raw.contains("😢") || raw.contains("🥺") || normalized.contains("dil toot") -> "🥺"
            raw.contains("🎉") || raw.contains("🥳") || normalized.contains("mubarak") || normalized.contains("promoted") -> "🎉"
            raw.contains("🔥") || normalized.contains("zabardast") || normalized.contains("nailed it") -> "🔥"
            else -> null
        }
        if (guaranteed != null) return guaranteed

        if (random.nextFloat() > probability) return null
        return when (mood) {
            Mood.ROMANTIC -> "❤️"
            Mood.HAPPY -> if (normalized.contains("haha") || normalized.contains("lol")) "😂" else "🧡"
            Mood.SAD, Mood.ANXIOUS, Mood.COMFORT -> "🥺"
            Mood.CELEBRATION -> "🎉"
            Mood.JEALOUSY_TEASING -> if (random.nextBoolean()) "😂" else "🔥"
            Mood.GOODBYE -> "🌙"
            else -> null
        }
    }

    fun isShortFollowUp(raw: String, normalized: String): Boolean {
        val clean = normalized.trim()
        if (clean.isEmpty()) return false
        val wordCount = clean.split(" ").filter { it.isNotBlank() }.size
        if (wordCount > 3) return false
        if (clean in followUpPhrases) return true
        val strippedQuestion = raw.trim().lowercase().trimEnd('?', '!', '.', ' ')
        return strippedQuestion in followUpPhrases
    }

    fun detectMood(raw: String, normalized: String): Mood {
        return detectMoodWithTrace(raw, FuzzyMatcher.normalizeWithTrace(normalized.ifBlank { raw })).mood
    }

    private fun detectMoodWithTrace(raw: String, trace: NormalizationTrace): MoodMatchResult {
        val normalized = trace.normalized
        val tokens = trace.tokens.toSet()

        if (normalized.isEmpty()) {
            for ((emojis, mood) in emojiMoodMap) {
                if (emojis.any { raw.contains(it) }) {
                    return MoodMatchResult(mood, 30, listOf("emoji"), emptyList())
                }
            }
            return MoodMatchResult(Mood.SHORT_EMOJI, 10, emptyList(), emptyList())
        }

        val scores = mutableMapOf<Mood, Int>()
        val hitsByMood = mutableMapOf<Mood, MutableList<String>>()
        val fuzzyByMood = mutableMapOf<Mood, MutableList<FuzzyKeywordHit>>()

        for ((mood, phrases) in keywordBuckets) {
            for (phrase in phrases) {
                if (phrase.contains(" ")) {
                    if (normalized.contains(phrase)) {
                        scores[mood] = (scores[mood] ?: 0) + 18
                        hitsByMood.getOrPut(mood) { mutableListOf() }.add(phrase)
                    }
                } else {
                    if (phrase in tokens) {
                        scores[mood] = (scores[mood] ?: 0) + 14
                        hitsByMood.getOrPut(mood) { mutableListOf() }.add(phrase)
                    } else if (phrase.length >= 6 && tokens.any { it.startsWith(phrase) }) {
                        scores[mood] = (scores[mood] ?: 0) + 10
                        hitsByMood.getOrPut(mood) { mutableListOf() }.add(phrase)
                    }
                }
            }
        }

        // If no exact phrase/word nailed it strongly, run lightweight typo fuzzy match on tokens
        val topExact = scores.maxOfOrNull { it.value } ?: 0
        if (topExact < 14) {
            for (token in tokens) {
                if (token.length < 4) continue
                for ((mood, phrases) in keywordBuckets) {
                    val fuzzy = FuzzyMatcher.findBestFuzzyMatch(token, phrases, mood) ?: continue
                    if (!fuzzy.isExact) {
                        val pts = (fuzzy.similarity * 11).toInt().coerceAtLeast(6)
                        scores[mood] = (scores[mood] ?: 0) + pts
                        fuzzyByMood.getOrPut(mood) { mutableListOf() }.add(fuzzy)
                    }
                }
            }
        }

        // Subtle emoji weights
        for ((emojis, mood) in emojiMoodMap) {
            if (emojis.any { raw.contains(it) }) {
                scores[mood] = (scores[mood] ?: 0) + 9
                hitsByMood.getOrPut(mood) { mutableListOf() }.add("emoji")
            }
        }

        val best = scores.maxByOrNull { it.value }
        return if (best != null && best.value > 0) {
            MoodMatchResult(
                mood = best.key,
                bestScore = best.value,
                matchedKeywords = hitsByMood[best.key].orEmpty().distinct(),
                fuzzyHits = fuzzyByMood[best.key].orEmpty()
            )
        } else if (raw.length <= 4 && raw.any { !it.isLetterOrDigit() && !it.isWhitespace() }) {
            MoodMatchResult(Mood.SHORT_EMOJI, 8, emptyList(), emptyList())
        } else {
            MoodMatchResult(Mood.NEUTRAL, 0, emptyList(), emptyList())
        }
    }

    private fun applyMoodCompatibilityGuard(currentMood: Mood, recentMoods: List<Mood>): Mood {
        val last = recentMoods.lastOrNull() ?: return currentMood
        val hadHeavyMood = recentMoods.takeLast(2).any { it == Mood.SAD || it == Mood.ANGRY || it == Mood.ANXIOUS }

        if (hadHeavyMood && (currentMood == Mood.NEUTRAL || currentMood == Mood.SHORT_EMOJI || currentMood == Mood.RANDOM_CHECKIN)) {
            return Mood.COMFORT
        }
        if ((last == Mood.SAD || last == Mood.ANGRY) && currentMood == Mood.JEALOUSY_TEASING) {
            return Mood.COMFORT
        }
        return currentMood
    }

    private fun pickBestLine(
        targetCategory: Mood,
        trace: NormalizationTrace,
        timeOfDay: TimeOfDay,
        bank: List<ReplyLine>,
        recentHashes: List<String>,
        avoidCheerful: Boolean,
        phoneticTokens: Set<String> = emptySet(),
        extraCleanedTokens: Set<String> = emptySet()
    ): PickedLineResult {
        if (bank.isEmpty()) {
            return PickedLineResult(
                line = ReplyLine(
                    text = "I'm right here with you. Tell me a bit more?",
                    category = Mood.FALLBACK.key,
                    normalizedHash = ShardJsonCodec.computeHash("fallback_empty", Mood.FALLBACK.key)
                ),
                score = 0,
                poolSize = 0,
                matchedKeywords = emptyList()
            )
        }

        val normalizedInput = trace.normalized
        val recentSet = recentHashes.take(maxNoRepeatWindow).toSet()
        val inputTokens = (trace.tokens.filter { it.length >= 2 } + extraCleanedTokens).toSet()

        fun matchKeyword(kw: String): Boolean {
            val k = kw.trim().lowercase()
            if (k.isEmpty()) return false
            if (k.contains(" ")) {
                if (normalizedInput.contains(k)) return true
                val parts = k.split(" ").filter { it.isNotBlank() }
                return parts.size >= 2 && parts.all { p ->
                    p in inputTokens || IntentUnderstandingPipeline.phoneticKey(p) in phoneticTokens
                }
            }
            if (k in inputTokens) return true
            val pk = IntentUnderstandingPipeline.phoneticKey(k)
            return pk.length >= 3 && pk in phoneticTokens
        }

        val categoryCandidates = bank.filter { it.category == targetCategory.key }
        val keywordCandidates = if (inputTokens.isNotEmpty() && !avoidCheerful) {
            bank.filter { line ->
                line.keywords.isNotBlank() && line.keywords.split(",").any { matchKeyword(it) }
            }
        } else emptyList()

        val rawPool = when {
            avoidCheerful && categoryCandidates.isNotEmpty() -> categoryCandidates
            keywordCandidates.isNotEmpty() -> (keywordCandidates + categoryCandidates).distinctBy { it.normalizedHash }
            categoryCandidates.isNotEmpty() -> categoryCandidates
            else -> bank.filter { it.category == Mood.FALLBACK.key || it.category == Mood.RANDOM_CHECKIN.key || it.category == Mood.NEUTRAL.key }
                .ifEmpty { bank }
        }

        val (moodSafePool, guardrailFiltered) = ToneGuardrails.filterCandidateLines(
            lines = rawPool,
            sensitiveContext = avoidCheerful
        )

        val freshPool = moodSafePool.filterNot { it.normalizedHash in recentSet }
        val workingPool = if (freshPool.isNotEmpty()) {
            freshPool
        } else {
            val recencyMap = recentHashes.withIndex().associate { (idx, hash) -> hash to idx }
            val maxIndex = recentHashes.size
            moodSafePool.sortedByDescending { recencyMap[it.normalizedHash] ?: maxIndex }.take(5)
        }

        val scored = workingPool.map { line ->
            var score = 0
            val matchedKws = mutableListOf<String>()
            if (line.keywords.isNotBlank()) {
                for (kw in line.keywords.split(",")) {
                    val trimmed = kw.trim()
                    if (matchKeyword(trimmed)) {
                        score += 6
                        matchedKws.add(trimmed)
                    }
                }
            }
            if (line.timeOfDay == timeOfDay.key) score += 5
            else if (line.timeOfDay == "any") score += 1
            if (avoidCheerful && (line.tone == "calm" || line.tone == "soft" || line.tone == "warm")) score += 4
            if (!line.isBuiltin) score += 2
            Triple(score, line, matchedKws)
        }

        val topScore = scored.maxOf { it.first }
        val topTier = scored.filter { it.first >= topScore - 1 }
        val winner = topTier[random.nextInt(topTier.size)]
        return PickedLineResult(winner.second, winner.first, moodSafePool.size, winner.third, guardrailFiltered)
    }

    private fun buildContextFollowUp(
        normalized: String,
        lastBotCategory: Mood,
        lastUserMood: Mood,
        timeOfDay: TimeOfDay,
        memory: MemorySlots,
        bank: List<ReplyLine>,
        recentHashes: List<String>
    ): ReplyLine {
        val isWhy = normalized.contains("why") || normalized.contains("kyun") || normalized == "q"
        val isReally = normalized.contains("sach") || normalized.contains("really") || normalized.contains("fr") || normalized.contains("seriously")

        val craftedOptions: List<String> = when {
            lastBotCategory == Mood.COMFORT || lastUserMood.isSensitiveLowMood -> when {
                isWhy -> listOf(
                    "Kyun ke jab mood heavy hota hai, choti si baatein bhi bohot bhari lagti hain. Main bas chahti hoon ke tum akela na feel karo.",
                    "Because you deserve someone who slows down with you instead of throwing fake positivity at you. I'm listening properly.",
                    "Simply because your peace matters to me, no big dramatic reason. Take a breath, okay?"
                )
                isReally -> listOf(
                    "Haan, sach mein. Main hawa mein nahi keh rahi — I genuinely mean it when I say I've got your back.",
                    "100% really. You don't have to carry every heavy thought silently.",
                    "Bilkul sach. Even on messy days, you're still doing better than you think."
                )
                else -> listOf(
                    "Haan... bas araam se raho. Agar dil kare to batao, what's actually bothering you underneath it all?",
                    "Yeah. No rush to fix it right now — just tell me if you want quiet company or to vent it out.",
                    "Phir yahi ke I'm not going anywhere. Take your time."
                )
            }
            lastBotCategory == Mood.ROMANTIC -> when {
                isWhy -> listOf(
                    "Kyun ke kuch log effortless hote hain — unke saath baat karte waqt time ka pata hi nahi chalta. 🧡",
                    "Because genuine warmth is rare, and talking to you feels like the calm part of the day.",
                    "Bas aise hi — some vibes just stick in your head in the best way."
                )
                isReally -> listOf(
                    "Sach mein, koi exaggeration nahi. You know I wouldn't say it just to fill space.",
                    "Haan sachi! Still blushing a little or pretending you're unbothered? 😌",
                    "Really really. You've got that quiet charm that's hard to ignore."
                )
                else -> listOf(
                    "Acha phir smile aayi ya nahi? Be honest with me. 🧡",
                    "Yeah... just wanted to say it out loud instead of keeping it quiet.",
                    "Aur kya — now it's your turn to tell me something sweet back."
                )
            }
            lastBotCategory == Mood.JEALOUSY_TEASING -> when {
                isWhy -> listOf(
                    "Kyun ke tumhe thora sa tang karne mein jo maza hai na, uska koi muqabla nahi. 😏",
                    "Because your reactions are way too entertaining to leave alone.",
                    "Just checking if you're still paying attention — looks like it worked!"
                )
                isReally -> listOf(
                    "Sach mein? Nah, I'm half joking, half observing... mostly keeping an eye on your drama level. 😂",
                    "Maybe 70% teasing, 30% serious — you guess which part is which.",
                    "Oh definitely, don't let it go to your head though!"
                )
                else -> listOf(
                    "Acha ji? Ab itna innocent mat bano, I saw that grin coming from here. 😏",
                    "Phir next move kya hai — comeback ya peaceful surrender?",
                    "Haan haan, keep pretending you aren't enjoying the banter."
                )
            }
            lastBotCategory == Mood.CELEBRATION || lastBotCategory == Mood.HAPPY -> when {
                isWhy -> listOf(
                    "Because good moments deserve proper hype! You worked through a lot to get here.",
                    "Kyun ke roz-roz itni achi vibe nahi milti — enjoy it fully without overthinking."
                )
                isReally -> listOf(
                    "Sach mein yaar! Own the win, you earned every bit of it. 🎉",
                    "100% really — don't downplay your own vibe today."
                )
                else -> listOf(
                    "Acha ab batao treat/celebration plan kya hai? ${memory.favoriteDrink.takeIf { it.isNotBlank() } ?: "Chai"} counts too! 😄",
                    "Phir is mood ko lock kar do — what's the best part of your day so far?"
                )
            }
            lastBotCategory == Mood.PHILOSOPHY_NOTES -> when {
                isWhy -> listOf(
                    "Because thinkers like Socrates, Nietzsche, and Ibn Sina weren't trying to sound clever — they were just noticing the same quiet human questions we still carry.",
                    "Kyun ke jab hum thora ruk ke sawaal poochte hain, roz ki bhag-daud ka shor khud hi kam ho jata hai."
                )
                isReally -> listOf(
                    "Haan, bilkul! Old notes from Athens, Cordoba, or Bukhara hit weirdly close to modern late-night overthinking.",
                    "Sach mein — good philosophy is supposed to feel grounded, not distant."
                )
                else -> listOf(
                    "Acha phir tumhara kya khayal hai — does that idea sit right with how you see life, or would you argue back?",
                    "Aur agar isko aaj ki life pe apply karo, what's the first small thing that shifts?"
                )
            }
            lastBotCategory == Mood.COURAGE_MOTIVATION -> when {
                isWhy -> listOf(
                    "Because momentum loves tiny honest starts — waiting to feel 100% brave usually just delays the good part.",
                    "Kyun ke asal confidence kaam shuru karne se pehle nahi, uske dauran banta hai."
                )
                else -> listOf(
                    "Phir chalo — next 20 minutes ka sirf ONE tiny target batao? Main cheer karne ke liye yahin hoon.",
                    "Fair! What's the smallest piece you can actually finish without burning out?"
                )
            }
            lastBotCategory == Mood.SLICE_OF_LIFE -> when {
                isWhy -> listOf(
                    "Because the best conversations rarely start with big resumes — they start with small street details, rain, chai, or random curiosity.",
                    "Kyun ke chhote-chhote lamhe hi asli kahani banate hain."
                )
                else -> listOf(
                    "Wait now I'm curious — what's your side of the scene? Window seat, night walk, or crowded bazaar?",
                    "Acha phir ek aur detail add karo — background mein kaunsa sound ya khushboo hoti?"
                )
            }
            timeOfDay == TimeOfDay.LATE_NIGHT -> listOf(
                "Raat ke is waqt sab kuch thora zyada real lagta hai na? Just saying what came to mind quietly. 🌙",
                "Late-night honesty mode — no rush, no noise, just checking in softly.",
                "Because the quiet hours make it easier to actually listen. Still feeling okay?"
            )
            else -> emptyList()
        }

        val bankFollowUps = bank.filter { it.category == Mood.FOLLOW_UP.key }
        val combined: List<ReplyLine> = craftedOptions.map { text ->
            ReplyLine(
                text = text,
                category = Mood.FOLLOW_UP.key,
                timeOfDay = timeOfDay.key,
                shardName = "context_v2_engine",
                isBuiltin = true,
                normalizedHash = ShardJsonCodec.computeHash(text, Mood.FOLLOW_UP.key)
            )
        } + bankFollowUps

        val recentSet = recentHashes.take(maxNoRepeatWindow).toSet()
        val fresh = combined.filterNot { it.normalizedHash in recentSet }
        val pool = if (fresh.isNotEmpty()) fresh else combined
        return pool[random.nextInt(pool.size)]
    }

    private fun applyTimeAndMoodPolish(
        baseText: String,
        category: Mood,
        userMood: Mood,
        recentMoods: List<Mood>,
        timeOfDay: TimeOfDay,
        memory: MemorySlots,
        bondLevel: BondLevel
    ): String {
        val wasHeavy = recentMoods.takeLast(2).any { it.isSensitiveLowMood }
        var text = weaveMemory(baseText, memory, forceSkipName = false, isSensitive = wasHeavy || userMood.isSensitiveLowMood)

        if (wasHeavy && userMood == Mood.GREETING && !text.lowercase().contains("feel")) {
            text = "$text Hope you're feeling a bit lighter than earlier."
        }

        if (timeOfDay == TimeOfDay.LATE_NIGHT &&
            !text.contains("🌙") &&
            !text.lowercase().contains("sleep") &&
            !text.lowercase().contains("neend") &&
            !text.lowercase().contains("rest") &&
            !text.lowercase().contains("raat") &&
            random.nextFloat() < 0.22f
        ) {
            text = when (category) {
                Mood.GOODBYE -> "$text Get proper sleep tonight. 🌙"
                Mood.COMFORT, Mood.SAD, Mood.TIRED, Mood.ANXIOUS -> "$text Don't push yourself too late tonight — get some rest soon. 🌙"
                else -> "$text Also, hope you're winding down soon, it's getting late. 🌙"
            }
        } else if (timeOfDay == TimeOfDay.MORNING &&
            category == Mood.GREETING &&
            !text.lowercase().contains("morning") &&
            !text.lowercase().contains("subah") &&
            random.nextFloat() < 0.45f
        ) {
            val drink = memory.favoriteDrink.takeIf { it.isNotBlank() } ?: "chai"
            text = "$text Good morning — hope your day starts easy (maybe with some $drink). ☀️"
        }

        return applyBondWarmth(text, bondLevel, category, wasHeavy || userMood.isSensitiveLowMood)
    }

    private fun applyBondWarmth(
        text: String,
        bondLevel: BondLevel,
        category: Mood,
        isSensitive: Boolean
    ): String {
        if (bondLevel.level < 3 || text.length > 130) return text.trim()
        if (random.nextFloat() > 0.22f) return text.trim()

        val closer = when {
            bondLevel.level >= 5 && isSensitive -> " You always know you're safe being honest here."
            bondLevel.level >= 4 && category == Mood.GOODBYE -> " Always glad we talked."
            bondLevel.level >= 3 && category == Mood.GREETING -> " Feels good catching up again."
            bondLevel.level >= 4 && category == Mood.COMFORT -> " I'm always in your corner."
            else -> ""
        }
        return (text + closer).trim()
    }

    fun weaveMemory(
        rawTemplate: String,
        memory: MemorySlots,
        forceSkipName: Boolean = false,
        isSensitive: Boolean = false
    ): String {
        var result = rawTemplate
        val callName = memory.preferredCallName

        val hadNamePlaceholder = result.contains("{name}") || result.contains("{nick}")
        val hadDrinkPlaceholder = result.contains("{drink}")
        val hadVibePlaceholder = result.contains("{vibe}")

        result = result
            .replace("{name}", if (memory.name.isNotBlank()) memory.name.trim() else callName)
            .replace("{nick}", if (memory.nickname.isNotBlank()) memory.nickname.trim() else callName)
            .replace("{drink}", memory.favoriteDrink.trim().ifBlank { "chai" })
            .replace("{vibe}", memory.currentVibe.trim().ifBlank { "chill" })

        result = result
            .replace(" ,", ",")
            .replace("  ", " ")
            .replace(", .", ".")
            .replace(", !", "!")
            .replace(", ?", "?")
            .trim()

        if (!memory.hasAny) return result

        if (!hadNamePlaceholder && !forceSkipName && callName.isNotBlank() &&
            !result.contains(callName, ignoreCase = true) &&
            result.length in 18..140 &&
            random.nextFloat() < 0.32f
        ) {
            result = when {
                result.endsWith("?") -> "${result.dropLast(1)}, $callName?"
                result.endsWith(".") -> "${result.dropLast(1)}, $callName."
                result.endsWith("!") -> "${result.dropLast(1)}, $callName!"
                else -> "$result, $callName"
            }
        } else if (!hadDrinkPlaceholder && !isSensitive && memory.favoriteDrink.isNotBlank() &&
            result.length in 24..110 &&
            !result.contains(memory.favoriteDrink, ignoreCase = true) &&
            (result.contains("break", ignoreCase = true) || result.contains("relax", ignoreCase = true) || result.contains("rest", ignoreCase = true)) &&
            random.nextFloat() < 0.45f
        ) {
            result = "$result Maybe grab some ${memory.favoriteDrink.trim()} too."
        } else if (!hadVibePlaceholder && memory.currentVibe.isNotBlank() &&
            !isSensitive &&
            !result.contains(memory.currentVibe, ignoreCase = true) &&
            random.nextFloat() < 0.14f
        ) {
            result = "$result Loving that ${memory.currentVibe.trim().lowercase()} vibe lately."
        }

        return result.trim()
    }

    fun detectMemoryHint(rawInput: String, current: MemorySlots): MemoryExtractionHint? {
        val text = rawInput.trim()
        val namePatterns = listOf(
            Regex("(?i)(?:my name is|i am called|mera naam)\\s+([A-Za-z]{2,18})(?:\\s+hai)?\\b"),
            Regex("(?i)(?:call me|mujhe)\\s+([A-Za-z]{2,16})(?:\\s+bulao)?\\b")
        )
        for ((index, regex) in namePatterns.withIndex()) {
            val match = regex.find(text) ?: continue
            val value = match.groupValues[1].trim().replaceFirstChar { it.uppercase() }
            val blacklisted = setOf("Fine", "Good", "Okay", "Tired", "Here", "Back", "Sad", "Happy", "Sorry", "Late")
            if (value in blacklisted) continue
            return if (index == 1 && current.nickname != value) {
                MemoryExtractionHint(slot = "nickname", value = value, label = "Save nickname: $value")
            } else if (index == 0 && current.name != value) {
                MemoryExtractionHint(slot = "name", value = value, label = "Save name: $value")
            } else null
        }

        val drinkPattern = Regex("(?i)(?:my fav(?:orite|ourite)? (?:drink|snack) is|i love drinking|mujhe pasand hai)\\s+([A-Za-z0-9 ]{3,24})")
        drinkPattern.find(text)?.let { match ->
            val value = match.groupValues[1].trim().trimEnd('.', '!', '?')
            if (value.isNotBlank() && !value.equals(current.favoriteDrink, ignoreCase = true)) {
                return MemoryExtractionHint(slot = "favoriteDrink", value = value, label = "Save drink/snack: $value")
            }
        }
        return null
    }

    fun calculateDeliveredDelay(speedMultiplier: Float): Long {
        return (260L + random.nextLong(180L)).let { (it * speedMultiplier).toLong().coerceAtLeast(40L) }
    }

    fun calculateStagedDelays(replyText: String, speedMultiplier: Float): Triple<Long, Long, Long> {
        val readingMs = (600L + random.nextLong(350L)).let { (it * speedMultiplier).toLong().coerceAtLeast(60L) }
        val thinkingMs = (750L + random.nextLong(600L)).let { (it * speedMultiplier).toLong().coerceAtLeast(80L) }
        val typingBase = (replyText.length * 15L).coerceIn(650L, 1950L) + random.nextLong(260L)
        val typingMs = (typingBase * speedMultiplier).toLong().coerceAtLeast(90L)
        return Triple(readingMs, thinkingMs, typingMs)
    }

    fun calculateFollowUpBubbleDelay(secondBubble: String, speedMultiplier: Float): Long {
        val base = (480L + secondBubble.length * 12L).coerceIn(600L, 1400L)
        return (base * speedMultiplier).toLong().coerceAtLeast(100L)
    }

    fun normalizeInput(text: String): String = FuzzyMatcher.normalizeWithTrace(text).normalized

    private fun pushMood(existing: List<Mood>, next: Mood): List<Mood> {
        return (existing + next).takeLast(maxMoodWindow)
    }
}
