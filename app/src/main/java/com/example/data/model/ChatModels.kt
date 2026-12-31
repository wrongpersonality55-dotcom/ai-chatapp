package com.example.data.model

enum class Mood(val label: String, val key: String) {
    GREETING("Greeting", "greeting"),
    HAPPY("Happy", "happy"),
    SAD("Sad", "sad"),
    ANGRY("Angry", "angry"),
    TIRED("Tired", "tired"),
    ROMANTIC("Romantic", "love_romantic"),
    ANXIOUS("Anxious", "anxious"),
    COMFORT("Comfort", "comfort"),
    JEALOUSY_TEASING("Teasing", "jealousy_teasing"),
    RANDOM_CHECKIN("Check-in", "random_checkin"),
    GOODBYE("Goodbye", "goodbyes"),
    CELEBRATION("Celebration", "celebrations"),
    COURAGE_MOTIVATION("Courage", "courage_motivation"),
    PHILOSOPHY_NOTES("Philosophy", "philosophy_notes"),
    SLICE_OF_LIFE("Slice of Life", "slice_of_life"),
    FOLLOW_UP("Follow-up", "follow_up"),
    SHORT_EMOJI("Emoji", "short_emoji"),
    NEUTRAL("Neutral", "neutral"),
    FALLBACK("Fallback", "fallback");

    val isSensitiveLowMood: Boolean
        get() = this == SAD || this == ANGRY || this == TIRED || this == ANXIOUS

    companion object {
        fun fromKey(raw: String?): Mood {
            if (raw.isNullOrBlank()) return NEUTRAL
            val clean = raw.trim().lowercase().replace("-", "_").replace(" ", "_")
            return when (clean) {
                "greeting", "greet", "hi", "hello", "salam" -> GREETING
                "happy", "joy", "excited", "good", "cheerful", "khush" -> HAPPY
                "sad", "hurt", "lonely", "down", "cry", "udaas", "dukh" -> SAD
                "angry", "mad", "annoyed", "upset", "gussa", "naraz" -> ANGRY
                "tired", "sleepy", "exhausted", "thaka", "neend" -> TIRED
                "love", "romantic", "love_romantic", "affection", "miss", "missing", "pyaar", "yaad" -> ROMANTIC
                "anxious", "stressed", "worried", "overthinking", "tension", "pareshan" -> ANXIOUS
                "comfort", "care", "support", "reassure", "hug", "tasalli", "dilaasa" -> COMFORT
                "jealous", "jealousy", "teasing", "jealousy_teasing", "playful", "flirt", "nakhra", "jalan", "masti" -> JEALOUSY_TEASING
                "checkin", "check_in", "random_checkin", "random", "kya_haal", "halchal" -> RANDOM_CHECKIN
                "bye", "goodbye", "goodbyes", "goodnight", "night", "khuda_hafiz", "allah_hafiz" -> GOODBYE
                "celebration", "celebrations", "congrats", "party", "mubarak", "win" -> CELEBRATION
                "courage", "motivation", "courage_motivation", "discipline", "project", "ship", "himmat", "hosla", "focus", "grind", "build" -> COURAGE_MOTIVATION
                "philosophy", "philosophy_notes", "socrates", "nietzsche", "ibn_sina", "rumi", "stoic", "aristotle", "epictetus", "ghazali", "falsafa", "hikmat", "wisdom" -> PHILOSOPHY_NOTES
                "slice_of_life", "slice", "life", "market", "bazaar", "travel", "safar", "rain", "barish", "stranger", "chai", "street", "walk" -> SLICE_OF_LIFE
                "follow_up", "followup", "why", "kyun", "context" -> FOLLOW_UP
                "emoji", "short_emoji", "short", "reaction" -> SHORT_EMOJI
                "fallback", "default", "generic" -> FALLBACK
                else -> entries.firstOrNull { it.key == clean } ?: NEUTRAL
            }
        }
    }
}

enum class TimeOfDay(val label: String, val shortLabel: String, val key: String) {
    AUTO("Auto", "Auto", "auto"),
    MORNING("Morning", "AM", "morning"),
    AFTERNOON("Afternoon", "PM", "afternoon"),
    EVENING("Evening", "Eve", "evening"),
    LATE_NIGHT("Late Night", "Night", "late_night");

    companion object {
        fun fromHour(hourOfDay: Int): TimeOfDay = when (hourOfDay) {
            in 5..11 -> MORNING
            in 12..16 -> AFTERNOON
            in 17..21 -> EVENING
            else -> LATE_NIGHT
        }

        fun fromKey(raw: String?): TimeOfDay {
            if (raw.isNullOrBlank()) return AUTO
            val clean = raw.trim().lowercase().replace("-", "_").replace(" ", "_")
            return when (clean) {
                "morning", "am", "subah" -> MORNING
                "afternoon", "pm", "noon", "dopahar" -> AFTERNOON
                "evening", "eve", "shaam" -> EVENING
                "late_night", "latenight", "night", "raat", "midnight" -> LATE_NIGHT
                else -> AUTO
            }
        }
    }
}

enum class PresenceStage(val statusText: String) {
    ONLINE("Online"),
    READING("Reading..."),
    THINKING("Thinking..."),
    TYPING("Typing...")
}

enum class DelaySpeed(val label: String, val multiplier: Float, val subtitle: String) {
    FAST("Fast", 0.30f, "Quick testing replies"),
    NATURAL("Natural", 1.0f, "Balanced human cadence"),
    LATE_NIGHT("Late-Night", 1.55f, "Slower, unhurried pauses");

    companion object {
        fun fromStorage(raw: String?): DelaySpeed = when (raw?.trim()?.uppercase()) {
            "FAST" -> FAST
            "LATE_NIGHT", "LATENIGHT", "SLOW" -> LATE_NIGHT
            "NATURAL", "REALISTIC", "NORMAL" -> NATURAL
            "INSTANT" -> FAST
            else -> NATURAL
        }
    }
}

enum class MessageSender {
    USER, BOT, SYSTEM
}

enum class MessageStatus {
    SENT, DELIVERED, READ
}

enum class BubbleFeedback(val storageKey: String, val label: String) {
    GOOD("GOOD", "Good"),
    OFF_TONE("OFF_TONE", "Off-Tone");

    companion object {
        fun fromStorage(raw: String?): BubbleFeedback? = when (raw?.trim()?.uppercase()) {
            "GOOD" -> GOOD
            "OFF_TONE", "OFFTONE" -> OFF_TONE
            else -> null
        }
    }
}

enum class ScenarioId(
    val title: String,
    val subtitle: String,
    val totalTurns: Int,
    val starterTag: String,
    val mood: Mood
) {
    LATE_NIGHT_CHECKIN(
        title = "Late-Night Check-In",
        subtitle = "Soft sleep check, quiet thoughts & wind-down",
        totalTurns = 3,
        starterTag = "Quiet Night",
        mood = Mood.COMFORT
    ),
    MISSING_EACH_OTHER(
        title = "Missing Each Other",
        subtitle = "Warm reassurance, shared memories & closeness",
        totalTurns = 3,
        starterTag = "Warm",
        mood = Mood.ROMANTIC
    ),
    PLAYFUL_TEASING(
        title = "Playful Teasing",
        subtitle = "Light banter, mini-jealousy & laughs",
        totalTurns = 3,
        starterTag = "Banter",
        mood = Mood.JEALOUSY_TEASING
    ),
    APOLOGY_MAKEUP(
        title = "Apology & Makeup",
        subtitle = "Cooling down, honesty & clearing the air",
        totalTurns = 3,
        starterTag = "Soft Reset",
        mood = Mood.COMFORT
    )
}

data class ActiveScenarioState(
    val scenarioId: ScenarioId,
    val turn: Int, // 1..totalTurns
    val lastBranchKey: String = ""
)

data class MemorySlots(
    val name: String = "",
    val nickname: String = "",
    val favoriteDrink: String = "",
    val currentVibe: String = "",
    // v7 Guided First-Contact profile fields
    val age: String = "",
    val qualification: String = "",
    val work: String = "",
    val city: String = "",
    val likes: String = ""
) {
    val hasAny: Boolean
        get() = name.isNotBlank() || nickname.isNotBlank() ||
            favoriteDrink.isNotBlank() || currentVibe.isNotBlank() ||
            age.isNotBlank() || qualification.isNotBlank() ||
            work.isNotBlank() || city.isNotBlank() || likes.isNotBlank()

    val preferredCallName: String
        get() = when {
            nickname.isNotBlank() -> nickname.trim()
            name.isNotBlank() -> name.trim()
            else -> ""
        }

    val filledCount: Int
        get() = listOf(
            name, nickname, age, qualification, work, city, likes, favoriteDrink, currentVibe
        ).count { it.isNotBlank() }

    val coreProfileFilledCount: Int
        get() = listOf(
            preferredCallName, age, qualification, work, city, likes
        ).count { it.isNotBlank() }

    val totalSlots: Int get() = 9
}

enum class IcebreakerField(
    val key: String,
    val label: String,
    val questionEn: String,
    val hintPlaceholder: String
) {
    NAME(
        key = "name",
        label = "Name / Nickname",
        questionEn = "By the way, what should I call you? (You can skip anytime.)",
        hintPlaceholder = "e.g., Hamza or Ash"
    ),
    AGE(
        key = "age",
        label = "Age",
        questionEn = "Quick intro question — how old are you?",
        hintPlaceholder = "e.g., 24"
    ),
    QUALIFICATION(
        key = "qualification",
        label = "Qualification / Education",
        questionEn = "What did you study, or what are you studying right now?",
        hintPlaceholder = "e.g., BS Computer Science"
    ),
    WORK(
        key = "work",
        label = "Work / Daily Focus",
        questionEn = "What kind of work or daily project keeps you busy?",
        hintPlaceholder = "e.g., Android developer, student, designer"
    ),
    CITY(
        key = "city",
        label = "City",
        questionEn = "Which city are you chatting from?",
        hintPlaceholder = "e.g., Lahore, Karachi, London"
    ),
    LIKES(
        key = "likes",
        label = "Likes / Favorites",
        questionEn = "Last intro question — what are a few things you really like (food, music, hobbies, or vibe)?",
        hintPlaceholder = "e.g., biryani, lo-fi music, evening walks"
    );

    fun valueFrom(memory: MemorySlots): String = when (this) {
        NAME -> memory.preferredCallName
        AGE -> memory.age
        QUALIFICATION -> memory.qualification
        WORK -> memory.work
        CITY -> memory.city
        LIKES -> memory.likes
    }

    companion object {
        fun fromKey(raw: String?): IcebreakerField? =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class PersonaQuestionType(val label: String) {
    WHAT_DO_YOU_DO("Persona: What I Do"),
    AGE("Persona: Age"),
    CITY("Persona: Where I Live"),
    LIKES("Persona: What I Like"),
    QUALIFICATION("Persona: Qualification"),
    IDENTITY("Persona: Who I Am")
}

data class ContextSnapshot(
    val recentMoods: List<Mood> = emptyList(),
    val lastBotCategory: Mood = Mood.GREETING,
    val lastBotText: String = "",
    val lastUserText: String = "",
    val activeScenario: ActiveScenarioState? = null,
    val effectiveTimeOfDay: TimeOfDay = TimeOfDay.EVENING,
    val timeOverride: TimeOfDay = TimeOfDay.AUTO,
    val historyWindowCount: Int = 0,
    val maxHistoryWindow: Int = 150
)

data class ChatMessage(
    val id: Long = 0,
    val text: String,
    val sender: MessageSender,
    val timestamp: Long = System.currentTimeMillis(),
    val status: MessageStatus = MessageStatus.READ,
    val moodTag: String? = null,
    val scenarioTag: String? = null,
    val sourceShard: String? = null,
    val reactionEmoji: String? = null,
    val quotedMessageId: Long? = null,
    val quotedText: String? = null,
    val quotedSender: String? = null,
    // v7 inline bubble feedback ("GOOD" / "OFF_TONE")
    val feedbackStatus: BubbleFeedback? = null
)

data class ReplyLine(
    val id: Long = 0,
    val text: String,
    val category: String,
    val keywords: String = "",
    val timeOfDay: String = "any",
    val language: String = "mix",
    val tone: String = "warm",
    val shardName: String = BUILTIN_SHARD,
    val isBuiltin: Boolean = true,
    val normalizedHash: String = ""
) {
    companion object {
        const val BUILTIN_SHARD = "core_v2_builtin"
    }
}

data class ShardSummary(
    val shardName: String,
    val count: Int,
    val isBuiltin: Boolean
)

data class CategoryCount(
    val category: String,
    val label: String,
    val count: Int,
    val isV2New: Boolean
)

data class LanguageCount(
    val language: String,
    val label: String,
    val count: Int
)

data class ImportSummary(
    val shardName: String,
    val added: Int,
    val duplicatesSkipped: Int,
    val invalidSkipped: Int,
    val totalInBankAfter: Int,
    val brokenSamples: List<String> = emptyList()
)

data class UnmatchedPhrase(
    val id: Long = 0,
    val phrase: String,
    val normalized: String,
    val hitCount: Int = 1,
    val lastSeenMs: Long = System.currentTimeMillis(),
    val timeOfDay: String = "any",
    // v8 General Input Understanding Pipeline metadata
    val cleaned: String = "",
    val phonetic: String = "",
    val topCandidates: String = ""
)

data class MemoryExtractionHint(
    val slot: String,
    val value: String,
    val label: String
)

enum class BondLevel(
    val level: Int,
    val title: String,
    val minPoints: Int,
    val nextLevelPoints: Int
) {
    NEW_VIBE(1, "New Vibe", 0, 15),
    WARMING_UP(2, "Warming Up", 15, 40),
    EASYGOING(3, "Easygoing", 40, 80),
    CLOSE_CONFIDANT(4, "Close Confidant", 80, 140),
    MIDNIGHT_CONSTANT(5, "Midnight Constant", 140, 220);

    companion object {
        fun fromPoints(points: Int): BondLevel = when {
            points >= 140 -> MIDNIGHT_CONSTANT
            points >= 80 -> CLOSE_CONFIDANT
            points >= 40 -> EASYGOING
            points >= 15 -> WARMING_UP
            else -> NEW_VIBE
        }
    }
}

data class MatchDebugTrace(
    val originalInput: String,
    val normalizedInput: String,
    val variantExpansions: List<String>,
    val ruleType: String,
    val matchedMood: Mood,
    val selectedCategory: Mood,
    val matchScore: Int,
    val matchedKeywords: List<String>,
    val fuzzyHits: List<String>,
    val timeOfDayUsed: TimeOfDay,
    val bondLevelUsed: Int,
    val moodGuardApplied: Boolean,
    val candidatePoolSize: Int,
    val winningLine: String,
    val winningShard: String,
    val bubblesPreview: List<String>,
    val reactionPreview: String?,
    val toneGuardrailNotes: List<String> = emptyList(),
    // v8 General Input Understanding Pipeline trace fields
    val phoneticInput: String = "",
    val negationDetected: Boolean = false,
    val topCandidatesSummary: List<String> = emptyList(),
    val clarificationTriggered: Boolean = false,
    val dynamicVocabSize: Int = 0
)

enum class ChatBubbleTheme(
    val displayName: String,
    val shortName: String,
    val description: String
) {
    OBSIDIAN_ORANGE(
        displayName = "Obsidian & Dark Orange",
        shortName = "Obsidian Orange",
        description = "Deep black canvas with warm burnt orange bubbles"
    ),
    DARK_GREEN_BLACK(
        displayName = "Dark Green & Black",
        shortName = "Dark Green",
        description = "Classic matte emerald green bubbles on pitch black"
    ),
    FOREST_NOIR(
        displayName = "Forest Noir",
        shortName = "Forest Noir",
        description = "Muted pine-charcoal surfaces with soft sage-green accents"
    );

    companion object {
        fun fromKey(raw: String?): ChatBubbleTheme =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
                ?: OBSIDIAN_ORANGE
    }
}

enum class WallpaperPreset(
    val displayName: String,
    val subtitle: String
) {
    MIDNIGHT_DOODLES("Midnight Doodles", "Classic subtle chat pattern"),
    FOREST_NOIR("Forest Noir", "Layered pine mist & quiet dusk"),
    OBSIDIAN_MINIMAL("Obsidian Minimal", "Clean dark velvet gradient"),
    EMERALD_GLOW("Emerald Glow", "Soft midnight green aurora"),
    CUSTOM_IMAGE("Custom Photo", "Your own local wallpaper");

    companion object {
        fun fromKey(raw: String?): WallpaperPreset =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
                ?: MIDNIGHT_DOODLES
    }
}

enum class AvatarPreset(
    val displayName: String
) {
    HOOR_PORTRAIT("Hoor"),
    CRESCENT_EMBER("Crescent"),
    CUSTOM_PHOTO("Custom");

    companion object {
        fun fromKey(raw: String?): AvatarPreset =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
                ?: HOOR_PORTRAIT
    }
}

data class ChatAppearance(
    val bubbleTheme: ChatBubbleTheme = ChatBubbleTheme.OBSIDIAN_ORANGE,
    val wallpaperPreset: WallpaperPreset = WallpaperPreset.MIDNIGHT_DOODLES,
    val customWallpaperPath: String = "",
    val wallpaperDim: Float = 0.35f,
    val wallpaperBlurDp: Float = 0f,
    val avatarPreset: AvatarPreset = AvatarPreset.HOOR_PORTRAIT,
    val customAvatarPath: String = ""
)

// ── v6 Shard Studio, Regression Tester, Backup & Performance Guard models ────

enum class ShardSplitMode(val label: String) {
    BY_MOOD("By Mood"),
    BY_LANGUAGE("By Language"),
    BY_SHARD("By Shard / Topic")
}

data class NearDuplicatePair(
    val keepText: String,
    val dropText: String,
    val category: String,
    val similarityPct: Int,
    val dropLineId: Long
)

data class ShardStudioAuditReport(
    val totalScanned: Int,
    val exactDuplicates: Int,
    val nearDuplicates: List<NearDuplicatePair>,
    val brokenEntries: List<String>,
    val checkedAtMs: Long = System.currentTimeMillis()
)

data class RegressionTestCase(
    val id: String,
    val label: String,
    val prompt: String,
    val expectedMoods: List<Mood>,
    val timeOfDay: TimeOfDay = TimeOfDay.EVENING,
    val seedLastBotCategory: Mood? = null,
    val seedLastBotText: String = "",
    val seedRecentMoods: List<Mood> = emptyList(),
    val expectNoFallback: Boolean = true,
    val checkNoRepeat: Boolean = false
)

data class RegressionCaseResult(
    val testCase: RegressionTestCase,
    val matchedMood: Mood,
    val selectedCategory: Mood,
    val ruleType: String,
    val score: Int,
    val sourceShard: String,
    val passedMood: Boolean,
    val passedNoRepeat: Boolean,
    val isFallback: Boolean,
    val replyPreview: String
) {
    val passed: Boolean
        get() = passedMood && passedNoRepeat && (!testCase.expectNoFallback || !isFallback)
}

data class RegressionSuiteReport(
    val totalCases: Int,
    val passedCount: Int,
    val fallbackCount: Int,
    val fallbackRatePct: Int,
    val noRepeatChecksPassed: Int,
    val noRepeatChecksTotal: Int,
    val durationMs: Long,
    val results: List<RegressionCaseResult>,
    val ranAtMs: Long = System.currentTimeMillis()
)

data class StorageHealthReport(
    val dbBytes: Long = 0L,
    val mediaBytes: Long = 0L,
    val totalMessages: Int = 0,
    val renderedCap: Int = 80,
    val totalBankLines: Int = 0,
    val unmatchedCount: Int = 0,
    val activeTimers: Int = 0,
    val lockedIdentityReady: Boolean = true,
    val launcherIconReady: Boolean = true,
    val avatarAssetsReady: Boolean = true,
    val wallpaperAssetsReady: Boolean = true
) {
    val totalBytes: Long get() = dbBytes + mediaBytes
}

data class BackupRestoreSummary(
    val preferencesRestored: Boolean,
    val memoryRestored: Boolean,
    val unmatchedImported: Int,
    val warnings: List<String> = emptyList()
)

// ── v7 Chat Audit & Reply Quality Pack models ────────────────────────────────

data class MultiTurnStep(
    val prompt: String,
    val expectedMoods: List<Mood>,
    val simulatedFastInterruptWith: String? = null,
    val checkNoRepeat: Boolean = true
)

data class MultiTurnScenarioSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val timeOfDay: TimeOfDay,
    val steps: List<MultiTurnStep>
)

data class MultiTurnStepResult(
    val stepIndex: Int,
    val userPrompt: String,
    val mergedInterruptPrompt: String? = null,
    val timerInterrupted: Boolean = false,
    val matchedMood: Mood,
    val selectedCategory: Mood,
    val ruleType: String,
    val sourceShard: String,
    val noRepeatPassed: Boolean,
    val isFallback: Boolean,
    val guardrailNotes: List<String>,
    val replyPreview: String,
    val passedMood: Boolean
) {
    val passed: Boolean get() = passedMood && noRepeatPassed && !isFallback
}

data class MultiTurnScenarioResult(
    val spec: MultiTurnScenarioSpec,
    val steps: List<MultiTurnStepResult>,
    val passedAllSteps: Boolean,
    val fallbackCount: Int,
    val guardrailTriggers: Int,
    val timerInterruptVerified: Boolean
)

data class ChatAuditSuiteReport(
    val scenarioCount: Int,
    val passedScenarios: Int,
    val totalTurns: Int,
    val fallbackCount: Int,
    val fallbackRatePct: Int,
    val noRepeatPassed: Int,
    val noRepeatTotal: Int,
    val guardrailTriggerCount: Int,
    val durationMs: Long,
    val scenarios: List<MultiTurnScenarioResult>,
    val ranAtMs: Long = System.currentTimeMillis()
)

data class MoodStat(
    val moodLabel: String,
    val count: Int,
    val sharePct: Int
)

data class TranscriptAuditSummary(
    val windowRequested: Int,
    val totalAudited: Int,
    val userMessages: Int,
    val botMessages: Int,
    val fallbackCount: Int,
    val fallbackRatePct: Int,
    val goodCount: Int,
    val offToneCount: Int,
    val queuedReviewCount: Int,
    val moodDistribution: List<MoodStat>,
    val recentOffTonePreviews: List<String>
)
