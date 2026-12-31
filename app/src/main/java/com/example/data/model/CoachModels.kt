package com.example.data.model

enum class CoachLevel(
    val shortLabel: String,
    val title: String,
    val subtitle: String,
    val order: Int
) {
    GREETINGS_SURVIVAL(
        shortLabel = "Greetings",
        title = "Greetings & Survival",
        subtitle = "Warm openings, polite pauses & everyday basics",
        order = 1
    ),
    DAILY_MICRO(
        shortLabel = "Micro-Lines",
        title = "Daily Micro-Sentences",
        subtitle = "Cozy 3–6 word spoken sentences for daily life",
        order = 2
    ),
    FRAME_SWAPS(
        shortLabel = "Frames",
        title = "Sentence-Frame Swaps",
        subtitle = "Flexible fill-in patterns you can reuse anywhere",
        order = 3
    ),
    ROMAN_URDU_BRIDGES(
        shortLabel = "Urdu Bridge",
        title = "Roman Urdu → English",
        subtitle = "Turn natural Urdu feelings into natural spoken English",
        order = 4
    ),
    SHORT_ROLEPLAYS(
        shortLabel = "Roleplays",
        title = "Short Roleplays",
        subtitle = "Quick 2-turn texting & real-life mini scenes",
        order = 5
    );

    companion object {
        fun fromKey(raw: String?): CoachLevel =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
                ?: GREETINGS_SURVIVAL
    }
}

data class CoachLesson(
    val id: String,
    val level: CoachLevel,
    val promptEn: String,
    val romanUrduHint: String,
    val targetPhrase: String,
    val frameNote: String
)

data class CoachFeedbackResult(
    val replyText: String,
    val bubbles: List<String>,
    val isCorrection: Boolean,
    val naturalAlternative: String? = null,
    val briefReason: String? = null,
    val retryPrompt: String? = null,
    val nextLevel: CoachLevel,
    val nextLessonIndex: Int,
    val nextRetryTarget: String,
    val completedAttempt: Boolean,
    val exitedCoach: Boolean = false,
    val pausedForMood: Boolean = false
)
