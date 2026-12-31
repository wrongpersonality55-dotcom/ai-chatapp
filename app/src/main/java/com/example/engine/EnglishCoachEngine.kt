package com.example.engine

import com.example.data.bank.CoachLessonBank
import com.example.data.model.CoachFeedbackResult
import com.example.data.model.CoachLesson
import com.example.data.model.CoachLevel
import com.example.data.model.Mood

private data class CorrectionRule(
    val id: String,
    val match: (String) -> Boolean,
    val naturalAlternative: String,
    val reason: String,
    val isRomanUrdu: Boolean
)

/**
 * Offline "Love + Gentle Spoken English Coach" engine.
 * - Off by default during venting / sadness / anger / anxiety / tiredness.
 * - Gives ONE natural spoken alternative, ONE brief reason, and ONE low-pressure retry prompt.
 * - Supports "skip / normal chat" anytime and never penalizes streak or bond on mistakes.
 */
object EnglishCoachEngine {

    private val exitPhrases = setOf(
        "skip", "skip coach", "skip this", "skip it", "normal chat", "back to normal",
        "stop coach", "coach off", "turn off coach", "pause coach", "exit coach",
        "bas normal baat", "normal baat", "rehne do", "rehny do", "choro", "chor do",
        "baad mein", "bad mein", "maybe later", "later", "no coach"
    )

    private val romanUrduSignalWords = setOf(
        "hai", "hain", "hoon", "hun", "tha", "thi", "the", "mein", "mujhe", "mera",
        "meri", "mere", "tum", "tumhari", "tumhara", "tumhein", "aap", "nahi", "nhi",
        "bohat", "bohot", "bht", "kya", "kyun", "kahan", "acha", "accha", "yaar",
        "yar", "bhai", "chalo", "thak", "neend", "dil", "bhari", "samajh", "bhook",
        "barish", "yaad", "peete", "karte", "karna", "raha", "rahi", "wala", "wali",
        "abhi", "aaj", "aj", "kal", "phir", "aur", "lekin", "matlab", "lagta", "lagi",
        "pareshan", "udaas", "gussa", "naraz", "shukriya", "khush", "chai", "baat",
        "kaam", "ghar", "raat", "subah", "shaam", "waqt", "thora", "zyada", "bilkul"
    )

    // Ordered most-specific first
    private val romanUrduRules: List<CorrectionRule> = listOf(
        CorrectionRule(
            id = "ur_heavy_heart",
            match = { it.contains("dil") && (it.contains("bhari") || it.contains("heavy") || it.contains("udaas")) },
            naturalAlternative = "My heart feels really heavy today.",
            reason = "In English, we pair 'heart feels heavy' with 'today' — simple and warm.",
            isRomanUrdu = true
        ),
        CorrectionRule(
            id = "ur_sleepy",
            match = { it.contains("neend aa rahi") || (it.contains("mujhe") && it.contains("neend")) || it.contains("so raha") || it.contains("so rahi") },
            naturalAlternative = "I'm starting to feel really sleepy.",
            reason = "English uses 'feel sleepy' or 'get sleepy' instead of translating 'sleep is coming'.",
            isRomanUrdu = true
        ),
        CorrectionRule(
            id = "ur_tired",
            match = { it.contains("thak gaya") || it.contains("thak gayi") || it.contains("bohot thak") || it.contains("thaka hua") },
            naturalAlternative = "I'm pretty exhausted right now.",
            reason = "'Pretty exhausted' or 'running low on energy' sounds like natural everyday English.",
            isRomanUrdu = true
        ),
        CorrectionRule(
            id = "ur_confused",
            match = { it.contains("samajh nahi") || it.contains("samajh nhi") || it.contains("smjh nhi") },
            naturalAlternative = "I can't quite figure this out.",
            reason = "Spoken English loves 'figure this out' instead of 'not understanding'.",
            isRomanUrdu = true
        ),
        CorrectionRule(
            id = "ur_chai",
            match = { it.contains("chai") && (it.contains("peete") || it.contains("pine") || it.contains("chalo") || it.contains("pi lein")) },
            naturalAlternative = "Let's grab some chai.",
            reason = "'Grab' makes casual invites sound relaxed and fluent.",
            isRomanUrdu = true
        ),
        CorrectionRule(
            id = "ur_miss",
            match = { it.contains("yaad aa rahi") || it.contains("tumhari yaad") || it.contains("yaad kar raha") },
            naturalAlternative = "I've been missing you.",
            reason = "'I've been missing you' feels softer and warmer than plain 'I miss you'.",
            isRomanUrdu = true
        ),
        CorrectionRule(
            id = "ur_talk_later",
            match = { it.contains("baad mein baat") || it.contains("bad mein baat") || it.contains("phir baat karte") },
            naturalAlternative = "Let's catch up a little later.",
            reason = "'Catch up later' is a cozy, natural texting goodbye.",
            isRomanUrdu = true
        ),
        CorrectionRule(
            id = "ur_liked_it",
            match = { it.contains("bohot acha laga") || it.contains("bohat acha laga") || it.contains("acha laga") || it.contains("maza aaya") },
            naturalAlternative = "I really loved that — it made my day.",
            reason = "Saying 'that made my day' captures the warmth behind 'bohot acha laga'.",
            isRomanUrdu = true
        ),
        CorrectionRule(
            id = "ur_mood_off",
            match = { it.contains("mood off") || it.contains("mood kharab") },
            naturalAlternative = "I'm feeling a little off today.",
            reason = "Native speakers say 'feeling a bit off' rather than 'mood is off'.",
            isRomanUrdu = true
        ),
        CorrectionRule(
            id = "ur_hungry",
            match = { it.contains("bhook lagi") || it.contains("bhuk lagi") || it.contains("bhook lag") },
            naturalAlternative = "I'm getting pretty hungry.",
            reason = "'Getting hungry' shows the feeling building up right now.",
            isRomanUrdu = true
        ),
        CorrectionRule(
            id = "ur_rain",
            match = { it.contains("barish ho rahi") || it.contains("baarish") },
            naturalAlternative = "It's raining gently outside right now.",
            reason = "Starting with 'It's raining...' is the shortest natural weather phrase.",
            isRomanUrdu = true
        ),
        CorrectionRule(
            id = "ur_how_are_you",
            match = { it.contains("kya haal") || it.contains("kaise ho") || it.contains("kaisi ho") || it.contains("kya scene") },
            naturalAlternative = "How's your day going so far?",
            reason = "Warmer and more conversational than repeating 'how are you?'.",
            isRomanUrdu = true
        ),
        CorrectionRule(
            id = "ur_busy",
            match = { it.contains("busy hoon") || it.contains("kaam mein busy") || it.contains("bohot kaam") },
            naturalAlternative = "I've got a lot on my plate today.",
            reason = "'A lot on my plate' is a classic spoken way to say you're super busy.",
            isRomanUrdu = true
        ),
        CorrectionRule(
            id = "ur_tension",
            match = { it.contains("tension mein") || it.contains("pareshan hoon") || it.contains("fikr ho rahi") },
            naturalAlternative = "I've got a lot on my mind right now.",
            reason = "Softer and more natural than 'I am in tension'.",
            isRomanUrdu = true
        ),
        CorrectionRule(
            id = "ur_sweet_compliment",
            match = { it.contains("tum bohat achi") || it.contains("tum bohot achi") || it.contains("bohot pyari") || it.contains("bohat achi ho") },
            naturalAlternative = "You're genuinely really sweet to talk to.",
            reason = "Adding 'genuinely' makes a warm compliment sound sincere.",
            isRomanUrdu = true
        ),
        CorrectionRule(
            id = "ur_what_doing",
            match = { it.contains("kya kar rahe") || it.contains("kya kar rahi") },
            naturalAlternative = "What are you up to right now?",
            reason = "'Up to' sounds friendlier and more natural than 'what are you doing?'.",
            isRomanUrdu = true
        ),
        CorrectionRule(
            id = "ur_thanks",
            match = { it.contains("bohot shukriya") || it.contains("bohat shukriya") || it.contains("shukriya") },
            naturalAlternative = "That means a lot, thank you.",
            reason = "Gives extra warmth beyond a plain 'thanks'.",
            isRomanUrdu = true
        )
    )

    private val brokenEnglishRules: List<CorrectionRule> = listOf(
        CorrectionRule(
            id = "en_i_am_agree",
            match = { Regex("\\bi\\s*(?:am|'m|m)\\s+agree\\b").containsMatchIn(it) },
            naturalAlternative = "I totally agree with you.",
            reason = "'Agree' is already a verb, so we skip 'am' before it.",
            isRomanUrdu = false
        ),
        CorrectionRule(
            id = "en_didnt_went",
            match = { Regex("\\bdid(?:n'?t|\\s+not)\\s+(went|ate|saw|came|did|bought|slept|got)\\b").containsMatchIn(it) },
            naturalAlternative = "I didn't go there today.",
            reason = "After 'didn't', use the simple base verb (go, eat, see, come).",
            isRomanUrdu = false
        ),
        CorrectionRule(
            id = "en_he_she_dont",
            match = { Regex("\\b(he|she|it)\\s+don'?t\\b").containsMatchIn(it) },
            naturalAlternative = "He doesn't mind at all.",
            reason = "With he/she/it, spoken English uses 'doesn't' instead of 'don't'.",
            isRomanUrdu = false
        ),
        CorrectionRule(
            id = "en_feeling_bore",
            match = { Regex("\\b(am|i'm|im|feeling|feel|so|very)\\s+bore\\b").containsMatchIn(it) },
            naturalAlternative = "I'm feeling a little bored right now.",
            reason = "Use 'bored' (-ed) for how you feel, and 'boring' (-ing) for the thing.",
            isRomanUrdu = false
        ),
        CorrectionRule(
            id = "en_having_headache",
            match = { Regex("\\b(am|'m|im)\\s+having\\s+(a\\s+)?(headache|fever|cold|cough|tension)\\b").containsMatchIn(it) },
            naturalAlternative = "I have a bit of a headache.",
            reason = "Simple 'I have' sounds much smoother than 'I am having' for symptoms.",
            isRomanUrdu = false
        ),
        CorrectionRule(
            id = "en_more_better",
            match = { Regex("\\bmore\\s+(better|easier|faster|bigger|nicer|happier)\\b").containsMatchIn(it) },
            naturalAlternative = "That feels much better now.",
            reason = "'Better' already means 'more good' — pair it with 'much' instead of 'more'.",
            isRomanUrdu = false
        ),
        CorrectionRule(
            id = "en_discuss_about",
            match = { Regex("\\bdiscuss\\s+about\\b").containsMatchIn(it) },
            naturalAlternative = "Let's talk about it gently.",
            reason = "'Discuss' already includes 'about', or you can say 'talk about'.",
            isRomanUrdu = false
        ),
        CorrectionRule(
            id = "en_explain_me",
            match = { Regex("\\bexplain\\s+me\\b").containsMatchIn(it) },
            naturalAlternative = "Could you explain that to me?",
            reason = "Add 'to' before 'me' after 'explain' — sounds crisp and polite.",
            isRomanUrdu = false
        ),
        CorrectionRule(
            id = "en_tell_to",
            match = { Regex("\\btold\\s+to\\s+(him|her|me|them|you)\\b").containsMatchIn(it) },
            naturalAlternative = "I told them I'd be there.",
            reason = "We skip 'to' right after 'tell / told' before a person.",
            isRomanUrdu = false
        ),
        CorrectionRule(
            id = "en_revert_back",
            match = { Regex("\\b(revert|return|reply)\\s+back\\b").containsMatchIn(it) },
            naturalAlternative = "I'll get back to you soon.",
            reason = "'Reply' and 'return' already mean back — 'get back to you' sounds super natural.",
            isRomanUrdu = false
        ),
        CorrectionRule(
            id = "en_have_years",
            match = { Regex("\\bi\\s+have\\s+\\d{1,3}\\s+years\\b").containsMatchIn(it) },
            naturalAlternative = "I'm 24 years old.",
            reason = "In English we use 'I am' (I'm) for age instead of 'I have'.",
            isRomanUrdu = false
        ),
        CorrectionRule(
            id = "en_very_like",
            match = { Regex("\\bi\\s+(very|so\\s+much)\\s+like\\b").containsMatchIn(it) },
            naturalAlternative = "I really like that.",
            reason = "Use 'really like' before a verb — 'very' only fits before adjectives.",
            isRomanUrdu = false
        ),
        CorrectionRule(
            id = "en_today_morning",
            match = { Regex("\\btoday\\s+(morning|afternoon|evening|night)\\b").containsMatchIn(it) },
            naturalAlternative = "This morning felt really calm.",
            reason = "English says 'this morning / tonight' rather than 'today morning'.",
            isRomanUrdu = false
        ),
        CorrectionRule(
            id = "en_myself_name",
            match = { Regex("^my\\s*self\\s+[a-z]+").containsMatchIn(it) },
            naturalAlternative = "Hi, I'm Hamza — nice to meet you!",
            reason = "Using 'I'm...' sounds much friendlier and more natural than 'Myself...'.",
            isRomanUrdu = false
        ),
        CorrectionRule(
            id = "en_you_are_knowing",
            match = { Regex("\\b(am|is|are)\\s+knowing\\b").containsMatchIn(it) },
            naturalAlternative = "I already know how that feels.",
            reason = "'Know' stays simple — we don't usually add '-ing' to it.",
            isRomanUrdu = false
        ),
        CorrectionRule(
            id = "en_yesterday_go",
            match = { Regex("\\byesterday\\s+i\\s+(go|come|eat|see|sleep|buy|meet)\\b").containsMatchIn(it) },
            naturalAlternative = "Yesterday I went out for a quick walk.",
            reason = "For yesterday, shift the verb into the past tense (went, came, saw).",
            isRomanUrdu = false
        ),
        CorrectionRule(
            id = "en_i_tension",
            match = { Regex("\\b(i\\s+am\\s+in\\s+tension|taking\\s+tension|too\\s+much\\s+tension)\\b").containsMatchIn(it) },
            naturalAlternative = "I've been feeling a bit stressed lately.",
            reason = "'Feeling stressed' or 'having a lot on my mind' sounds like everyday English.",
            isRomanUrdu = false
        ),
        CorrectionRule(
            id = "en_raining_heavy",
            match = { Regex("\\braining\\s+heavy\\b").containsMatchIn(it) },
            naturalAlternative = "It's pouring outside right now.",
            reason = "'Pouring' or 'raining hard' sounds crisp and vivid.",
            isRomanUrdu = false
        ),
        CorrectionRule(
            id = "en_i_no_have",
            match = { Regex("\\bi\\s+(no\\s+have|not\\s+have|dont\\s+got)\\b").containsMatchIn(it) },
            naturalAlternative = "I don't really have time right now.",
            reason = "'I don't have' is the smooth everyday phrasing.",
            isRomanUrdu = false
        ),
        CorrectionRule(
            id = "en_good_in",
            match = { Regex("\\bgood\\s+in\\s+(english|speaking|coding|drawing|cooking|music)\\b").containsMatchIn(it) },
            naturalAlternative = "I'm getting better at spoken English.",
            reason = "We pair 'good' and 'better' with 'at' for skills.",
            isRomanUrdu = false
        ),
        CorrectionRule(
            id = "en_sleep_coming",
            match = { Regex("\\bsleep\\s+is\\s+coming\\b").containsMatchIn(it) },
            naturalAlternative = "I'm starting to feel sleepy.",
            reason = "English uses 'feel sleepy' rather than 'sleep is coming'.",
            isRomanUrdu = false
        ),
        CorrectionRule(
            id = "en_one_time",
            match = { Regex("\\bi\\s+want\\s+to\\s+speak\\s+good\\s+english\\b").containsMatchIn(it) },
            naturalAlternative = "I want to get more comfortable speaking English.",
            reason = "'Get more comfortable speaking' sounds confident and realistic.",
            isRomanUrdu = false
        )
    )

    fun isExitCoachPhrase(normalized: String): Boolean {
        val clean = normalized.trim().lowercase()
        if (clean.isEmpty()) return false
        if (clean in exitPhrases) return true
        return exitPhrases.any { it.contains(" ") && clean.contains(it) }
    }

    private val ventingSignalPhrases = setOf(
        "sad", "sadness", "cry", "crying", "tears", "lonely", "alone", "hurt", "broken", "empty",
        "depressed", "udaas", "dukh", "ronay", "rona", "akela", "akeli", "dil toot", "dil bhari",
        "heavy heart", "nobody cares", "angry", "mad", "furious", "pissed", "annoyed", "frustrated",
        "hate", "irritated", "gussa", "naraz", "bakwas", "dimag kharab", "sick of", "fed up",
        "anxious", "anxiety", "panic", "stress", "stressed", "overthinking", "pareshan", "ghabra",
        "exhausted", "burned out", "burnout", "drained", "no energy", "zero energy", "rough day", "hard day"
    )

    private val ventingEmojis = listOf("😢", "😭", "💔", "🥺", "😞", "😔", "😡", "🤬", "😤", "😠", "💢", "😰", "😨")

    /**
     * Coach Mode must step back automatically during genuine venting, sadness, anger, or anxiety.
     * Ignores fuzzy-only collisions like "some" ≈ "sone" and avoids breaking active lesson retries.
     */
    fun shouldAutoPauseForMood(
        rawInput: String,
        normalized: String,
        detectedMood: Mood,
        recentMoods: List<Mood>
    ): Boolean {
        if (ventingEmojis.any { rawInput.contains(it) }) return true
        val lowerRaw = rawInput.lowercase()
        val lowerNorm = normalized.lowercase()
        val tokens = lowerNorm.split(Regex("\\s+")).filter { it.isNotBlank() }.toSet()
        val hasExplicitVenting = ventingSignalPhrases.any { phrase ->
            if (phrase.contains(" ")) lowerNorm.contains(phrase) || lowerRaw.contains(phrase)
            else phrase in tokens
        }
        if (hasExplicitVenting) return true
        return detectedMood == Mood.COMFORT && recentMoods.takeLast(1).any { it.isSensitiveLowMood }
    }

    fun getCurrentLesson(lessons: List<CoachLesson>, level: CoachLevel, index: Int): CoachLesson {
        val levelLessons = CoachLessonBank.lessonsForLevel(lessons, level)
        val safeIdx = ((index % levelLessons.size) + levelLessons.size) % levelLessons.size
        return levelLessons[safeIdx]
    }

    fun advanceLessonPosition(
        lessons: List<CoachLesson>,
        currentLevel: CoachLevel,
        currentIndex: Int
    ): Pair<CoachLevel, Int> {
        val levelLessons = CoachLessonBank.lessonsForLevel(lessons, currentLevel)
        if (currentIndex + 1 < levelLessons.size) {
            return currentLevel to (currentIndex + 1)
        }
        val allLevels = CoachLevel.entries
        val nextLevelIdx = (allLevels.indexOf(currentLevel) + 1) % allLevels.size
        return allLevels[nextLevelIdx] to 0
    }

    fun isRomanUrduText(normalized: String): Boolean {
        val tokens = normalized.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return false
        val hits = tokens.count { it in romanUrduSignalWords }
        return hits >= 2 || (tokens.size <= 3 && hits >= 1)
    }

    fun processCoachTurn(
        rawInput: String,
        normalized: String,
        detectedMood: Mood,
        recentMoods: List<Mood>,
        level: CoachLevel,
        lessonIndex: Int,
        retryTarget: String,
        lessons: List<CoachLesson>
    ): CoachFeedbackResult {
        val cleanRaw = rawInput.trim()
        val lowerRaw = cleanRaw.lowercase()
        val lowerNorm = normalized.trim().lowercase()

        // 1. User asked to skip / return to normal chat anytime
        if (isExitCoachPhrase(lowerNorm)) {
            val exitLine = "Of course — Coach Mode is off now. Back to normal chat whenever you like, no pressure at all. 🧡"
            return CoachFeedbackResult(
                replyText = exitLine,
                bubbles = listOf(exitLine),
                isCorrection = false,
                nextLevel = level,
                nextLessonIndex = lessonIndex,
                nextRetryTarget = "",
                completedAttempt = false,
                exitedCoach = true
            )
        }

        val currentLesson = getCurrentLesson(lessons, level, lessonIndex)

        // 2. Check if user cleanly completed a previous retry prompt BEFORE auto-pause checks
        if (retryTarget.isNotBlank() && matchesTargetLoosely(lowerRaw, retryTarget.lowercase())) {
            val (nextLv, nextIdx) = advanceLessonPosition(lessons, level, lessonIndex)
            val nextLesson = getCurrentLesson(lessons, nextLv, nextIdx)
            val praise = "Yes! That sounded so natural and warm. 🧡"
            val nextInvite = "Whenever you're ready for the next one (${nextLv.shortLabel}): ${nextLesson.promptEn}"
            return CoachFeedbackResult(
                replyText = "$praise $nextInvite",
                bubbles = listOf(praise, nextInvite),
                isCorrection = false,
                nextLevel = nextLv,
                nextLessonIndex = nextIdx,
                nextRetryTarget = "",
                completedAttempt = true
            )
        }

        // 3. Auto-pause immediately if user is venting, angry, sad, or anxious
        val isEchoingCurrentLesson = matchesTargetLoosely(lowerRaw, currentLesson.targetPhrase.lowercase())
        if (!isEchoingCurrentLesson && shouldAutoPauseForMood(cleanRaw, lowerNorm, detectedMood, recentMoods)) {
            return CoachFeedbackResult(
                replyText = "",
                bubbles = emptyList(),
                isCorrection = false,
                nextLevel = level,
                nextLessonIndex = lessonIndex,
                nextRetryTarget = "",
                completedAttempt = false,
                pausedForMood = true
            )
        }

        // 4. Match specific Roman Urdu bridge or broken-English spoken rule
        val matchedRule = romanUrduRules.firstOrNull { it.match(lowerRaw) || it.match(lowerNorm) }
            ?: brokenEnglishRules.firstOrNull { it.match(lowerRaw) || it.match(lowerNorm) }

        if (matchedRule != null) {
            val intro = if (matchedRule.isRomanUrdu) {
                "Love how honestly you say that! Here's a natural way in English:"
            } else {
                "You got the meaning across clearly! One softer way people usually say it:"
            }
            val core = "$intro\n\"${matchedRule.naturalAlternative}\"\nWhy: ${matchedRule.reason}"
            val retry = "No rush — try saying it in your own words once, or tap Skip for normal chat."
            return CoachFeedbackResult(
                replyText = "$core\n$retry",
                bubbles = listOf(core, retry),
                isCorrection = true,
                naturalAlternative = matchedRule.naturalAlternative,
                briefReason = matchedRule.reason,
                retryPrompt = retry,
                nextLevel = level,
                nextLessonIndex = lessonIndex,
                nextRetryTarget = matchedRule.naturalAlternative,
                completedAttempt = false
            )
        }

        // 5. Generic Roman Urdu fallback (still gentle, never harsh, offers active lesson target)
        if (isRomanUrduText(lowerNorm)) {
            val core = "Love the vibe — in natural spoken English, you could try:\n\"${currentLesson.targetPhrase}\"\nWhy: ${currentLesson.frameNote}"
            val retry = "Want to give that phrase a quick try, or say \"normal chat\" to skip?"
            return CoachFeedbackResult(
                replyText = "$core\n$retry",
                bubbles = listOf(core, retry),
                isCorrection = true,
                naturalAlternative = currentLesson.targetPhrase,
                briefReason = currentLesson.frameNote,
                retryPrompt = retry,
                nextLevel = level,
                nextLessonIndex = lessonIndex,
                nextRetryTarget = currentLesson.targetPhrase,
                completedAttempt = false
            )
        }

        // 6. Clean English attempt — celebrate warmly and advance to next micro-lesson!
        val matchedCurrentLesson = matchesTargetLoosely(lowerRaw, currentLesson.targetPhrase.lowercase())
        val (nextLv, nextIdx) = advanceLessonPosition(lessons, level, lessonIndex)
        val nextLesson = getCurrentLesson(lessons, nextLv, nextIdx)
        val praise = if (matchedCurrentLesson) {
            "Nailed it — that sounded effortlessly natural! 🧡"
        } else {
            "That came across super clearly and naturally! Keep that calm flow going. 🧡"
        }
        val followUp = "Next gentle prompt (${nextLv.shortLabel}): ${nextLesson.promptEn}"
        return CoachFeedbackResult(
            replyText = "$praise $followUp",
            bubbles = listOf(praise, followUp),
            isCorrection = false,
            nextLevel = nextLv,
            nextLessonIndex = nextIdx,
            nextRetryTarget = "",
            completedAttempt = true
        )
    }

    private fun matchesTargetLoosely(userLower: String, targetLower: String): Boolean {
        val stopWords = setOf("a", "an", "the", "to", "is", "are", "i", "it", "in", "on", "of", "for", "my", "you", "your", "im")
        val targetTokens = targetLower.replace(Regex("[^a-z0-9'\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 && it !in stopWords }
            .distinct()
        if (targetTokens.isEmpty()) return false
        val userTokens = userLower.replace(Regex("[^a-z0-9'\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .toSet()
        val hits = targetTokens.count { it in userTokens }
        return hits.toFloat() / targetTokens.size.toFloat() >= 0.5f
    }
}
