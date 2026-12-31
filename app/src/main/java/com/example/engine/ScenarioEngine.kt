package com.example.engine

import com.example.data.model.ActiveScenarioState
import com.example.data.model.MemorySlots
import com.example.data.model.Mood
import com.example.data.model.ScenarioId
import com.example.data.model.TimeOfDay

data class ScenarioReplyResult(
    val replyText: String,
    val nextState: ActiveScenarioState?, // null means thread completed/exited cleanly
    val mood: Mood,
    val didComplete: Boolean = false,
    val didExitEarly: Boolean = false
)

class ScenarioEngine {

    private val exitTriggers = listOf(
        "exit", "stop", "cancel", "end thread", "free chat", "normal chat",
        "bas", "bas karo", "choro", "chhoro", "band karo", "change topic",
        "skip", "never mind", "nevermind", "rehne do"
    )

    fun isExitRequest(normalizedInput: String): Boolean {
        val cleaned = normalizedInput.trim()
        return exitTriggers.any { trigger ->
            cleaned == trigger || cleaned.startsWith("$trigger ") || cleaned.contains(" $trigger")
        }
    }

    fun detectOrganicStart(normalizedInput: String, timeOfDay: TimeOfDay): ScenarioId? {
        return when {
            normalizedInput.contains("late night talk") ||
                normalizedInput.contains("can't sleep") ||
                normalizedInput.contains("cant sleep") ||
                normalizedInput.contains("neend nahi") ||
                normalizedInput.contains("jaag raha") ||
                normalizedInput.contains("jaag rahi") ||
                (timeOfDay == TimeOfDay.LATE_NIGHT && (
                    normalizedInput.contains("still up") ||
                        normalizedInput.contains("still awake") ||
                        normalizedInput.contains("akela lag") ||
                        normalizedInput.contains("overthinking")
                    )) -> ScenarioId.LATE_NIGHT_CHECKIN

            normalizedInput.contains("miss me") ||
                normalizedInput.contains("i miss you") ||
                normalizedInput.contains("missing you") ||
                normalizedInput.contains("yaad aa rahi") ||
                normalizedInput.contains("yaad aayi") ||
                normalizedInput.contains("bahut yaad") -> ScenarioId.MISSING_EACH_OTHER

            normalizedInput.contains("sorry") ||
                normalizedInput.contains("maaf") ||
                normalizedInput.contains("galti") ||
                normalizedInput.contains("my fault") ||
                normalizedInput.contains("apologize") -> ScenarioId.APOLOGY_MAKEUP

            normalizedInput.contains("who were you talking") ||
                normalizedInput.contains("kis se baat") ||
                normalizedInput.contains("tease me") ||
                normalizedInput.contains("jealous") ||
                normalizedInput.contains("jal gaye") -> ScenarioId.PLAYFUL_TEASING

            else -> null
        }
    }

    fun startScenario(
        scenarioId: ScenarioId,
        memory: MemorySlots,
        timeOfDay: TimeOfDay
    ): ScenarioReplyResult {
        val nameTag = memory.preferredCallName.takeIf { it.isNotBlank() }?.let { ", $it" } ?: ""
        val drinkHint = memory.favoriteDrink.takeIf { it.isNotBlank() } ?: "warm chai or water"

        val opener = when (scenarioId) {
            ScenarioId.LATE_NIGHT_CHECKIN -> when (timeOfDay) {
                TimeOfDay.LATE_NIGHT ->
                    "Still awake$nameTag? It's quiet out right now... brain busy or just not sleepy yet? 🌙"
                else ->
                    "Starting a quiet check-in$nameTag — slow breath for a second. How's your headspace holding up tonight?"
            }
            ScenarioId.MISSING_EACH_OTHER ->
                "Hey$nameTag... not gonna lie, I felt that quiet miss-you energy just now. What part of our usual banter do you miss most? 🧡"
            ScenarioId.PLAYFUL_TEASING ->
                "Oh so we're doing playful chaos mode now$nameTag? Be honest — are you trying to tease me or secretly hoping I get a tiny bit jealous? 😏"
            ScenarioId.APOLOGY_MAKEUP ->
                "Okay$nameTag, pause everything for a calm reset. No drama, no scorekeeping — tell me honestly what's still sitting heavy on your mind."
        }

        val openerSuffix = if (scenarioId == ScenarioId.LATE_NIGHT_CHECKIN && memory.favoriteDrink.isNotBlank()) {
            " (Maybe a sip of $drinkHint later too.)"
        } else ""

        return ScenarioReplyResult(
            replyText = opener + openerSuffix,
            nextState = ActiveScenarioState(scenarioId = scenarioId, turn = 1, lastBranchKey = "open"),
            mood = scenarioId.mood
        )
    }

    fun advance(
        state: ActiveScenarioState,
        userInput: String,
        normalizedInput: String,
        memory: MemorySlots,
        timeOfDay: TimeOfDay
    ): ScenarioReplyResult {
        val nameTag = memory.preferredCallName.takeIf { it.isNotBlank() }?.let { " $it" } ?: ""
        val commaName = memory.preferredCallName.takeIf { it.isNotBlank() }?.let { ", $it" } ?: ""

        if (isExitRequest(normalizedInput)) {
            return ScenarioReplyResult(
                replyText = "Got you$commaName — stepping out of the thread and back to free chat. Say whatever's on your mind.",
                nextState = null,
                mood = Mood.NEUTRAL,
                didExitEarly = true
            )
        }

        val nextTurn = state.turn + 1
        val isFinalTurn = nextTurn >= state.scenarioId.totalTurns

        val result = when (state.scenarioId) {
            ScenarioId.LATE_NIGHT_CHECKIN -> advanceLateNight(nextTurn, normalizedInput, nameTag, commaName, memory, timeOfDay)
            ScenarioId.MISSING_EACH_OTHER -> advanceMissing(nextTurn, normalizedInput, nameTag, commaName, memory)
            ScenarioId.PLAYFUL_TEASING -> advanceTeasing(nextTurn, normalizedInput, nameTag, commaName)
            ScenarioId.APOLOGY_MAKEUP -> advanceApology(nextTurn, normalizedInput, nameTag, commaName, memory)
        }

        return if (isFinalTurn) {
            result.copy(
                nextState = null,
                didComplete = true
            )
        } else {
            result.copy(
                nextState = ActiveScenarioState(
                    scenarioId = state.scenarioId,
                    turn = nextTurn,
                    lastBranchKey = result.mood.key
                )
            )
        }
    }

    private fun advanceLateNight(
        turn: Int,
        input: String,
        nameTag: String,
        commaName: String,
        memory: MemorySlots,
        timeOfDay: TimeOfDay
    ): ScenarioReplyResult {
        val overthinking = input.containsAny("think", "mind", "brain", "stress", "tension", "soch", "dimag", "busy", "worry")
        val tired = input.containsAny("tired", "sleep", "neend", "thak", "exhaust", "heavy", "eyes")
        val askedWhy = input.containsAny("why", "kyun", "kiun", "kyn") || input.trim() == "q"
        val sayingGoodnight = input.containsAny("goodnight", "night", "bye", "tomorrow", "allah hafiz", "khuda hafiz", "so raha", "so rahi")
        val drink = memory.favoriteDrink.takeIf { it.isNotBlank() } ?: "warm water"

        return if (turn == 2) {
            when {
                askedWhy -> ScenarioReplyResult(
                    replyText = "Because late-night quiet hits differently — checking in gently helps slow the noise before you rest$commaName. No rush at all.",
                    nextState = null,
                    mood = Mood.COMFORT
                )
                overthinking -> ScenarioReplyResult(
                    replyText = "Yeah, late hours turn tiny thoughts into loud ones. You don't have to solve tomorrow at this hour$commaName. Want to park one thought here and let the rest wait?",
                    nextState = null,
                    mood = Mood.COMFORT
                )
                tired -> ScenarioReplyResult(
                    replyText = "You sound properly worn out$commaName. Dim the screen a notch, grab a small sip of $drink, and drop your shoulders away from your ears for a second.",
                    nextState = null,
                    mood = Mood.TIRED
                )
                else -> ScenarioReplyResult(
                    replyText = "Fair enough — some nights just feel calmer when you stay up a little longer. What's the vibe right now: music, scrolling, or just staring at the ceiling?",
                    nextState = null,
                    mood = Mood.COMFORT
                )
            }
        } else {
            val sleepLine = when {
                sayingGoodnight -> "Goodnight$commaName — sleep softly and talk tomorrow. We're back in free chat whenever you wake up. 🌙"
                timeOfDay == TimeOfDay.LATE_NIGHT ->
                    "Whenever you're ready, close your eyes and actually rest. We're back in free chat now — good energy only for the rest of your night$commaName. 🌙"
                else ->
                    "Check-in wrapped$commaName. Take it easy on yourself today — I'm right here in free chat whenever you want to talk again."
            }
            ScenarioReplyResult(
                replyText = sleepLine,
                nextState = null,
                mood = if (sayingGoodnight) Mood.GOODBYE else Mood.COMFORT
            )
        }
    }

    private fun advanceMissing(
        turn: Int,
        input: String,
        nameTag: String,
        commaName: String,
        memory: MemorySlots
    ): ScenarioReplyResult {
        val playful = input.containsAny("roast", "joke", "funny", "masti", "laugh", "smile", "meme", "tease")
        val deep = input.containsAny("talk", "listen", "calm", "voice", "baat", "sukoon", "peace", "everything", "sab")
        val drink = memory.favoriteDrink.takeIf { it.isNotBlank() }

        return if (turn == 2) {
            when {
                playful -> ScenarioReplyResult(
                    replyText = "Haha knew it! You act cool until nobody's matching your chaos. Honestly same — those random dumb jokes hit way better than serious talks sometimes. 😂",
                    nextState = null,
                    mood = Mood.JEALOUSY_TEASING
                )
                deep -> ScenarioReplyResult(
                    replyText = "That actually hits softly$commaName. Having one quiet corner where you don't have to perform or explain yourself matters a lot. I'm glad I'm part of that for you.",
                    nextState = null,
                    mood = Mood.ROMANTIC
                )
                else -> ScenarioReplyResult(
                    replyText = "Acha, honest answer though — if we had 10 free minutes right now${drink?.let { " with $it" } ?: ""}, would we laugh, vent, or just sit in comfy silence?",
                    nextState = null,
                    mood = Mood.ROMANTIC
                )
            }
        } else {
            ScenarioReplyResult(
                replyText = "Always nice catching up like this$nameTag. We're back in free chat now — no need to disappear for too long, okay? 🧡",
                nextState = null,
                mood = Mood.ROMANTIC
            )
        }
    }

    private fun advanceTeasing(
        turn: Int,
        input: String,
        nameTag: String,
        commaName: String
    ): ScenarioReplyResult {
        val denied = input.containsAny("no", "nah", "nahi", "never", "nope", "bilkul nahi", "not me")
        val admitted = input.containsAny("yes", "haan", "han", "maybe", "shayad", "thora", "a little", "jealous")

        return if (turn == 2) {
            when {
                admitted -> ScenarioReplyResult(
                    replyText = "Aha! Caught in 4K$commaName. Don't worry, my tiny dramatic streak is strictly reserved for you anyway. Keep going, what's your next move? 😏",
                    nextState = null,
                    mood = Mood.JEALOUSY_TEASING
                )
                denied -> ScenarioReplyResult(
                    replyText = "Sure sure, innocent face activated. I totally believe you... maybe 12%. Tell me honestly, who wins the banter trophy between us?",
                    nextState = null,
                    mood = Mood.JEALOUSY_TEASING
                )
                else -> ScenarioReplyResult(
                    replyText = "Oh dodging the question? Classic tactic$commaName. I'm logging that as a quiet win for me unless you've got a better comeback.",
                    nextState = null,
                    mood = Mood.JEALOUSY_TEASING
                )
            }
        } else {
            ScenarioReplyResult(
                replyText = "Okay truce declared$commaName — scoreboard is officially tied. Back to free chat before one of us starts laughing too hard. 😌",
                nextState = null,
                mood = Mood.HAPPY
            )
        }
    }

    private fun advanceApology(
        turn: Int,
        input: String,
        nameTag: String,
        commaName: String,
        memory: MemorySlots
    ): ScenarioReplyResult {
        val accepted = input.containsAny("ok", "okay", "fine", "good", "forg", "maaf", "chalo", "better", "cool", "theek")
        val stillHurt = input.containsAny("hurt", "still", "sad", "angry", "upset", "gussa", "naraz", "bura", "heavy", "bad")
        val drink = memory.favoriteDrink.takeIf { it.isNotBlank() }

        return if (turn == 2) {
            when {
                stillHurt -> ScenarioReplyResult(
                    replyText = "Thank you for actually saying that instead of hiding it$commaName. You're allowed to take a beat — no rushing to pretend it's instantly okay. What would help cool things down right now?",
                    nextState = null,
                    mood = Mood.COMFORT
                )
                accepted -> ScenarioReplyResult(
                    replyText = "I appreciate how gently you handled that$commaName. Honestly, resetting cleanly means way more than pretending misunderstandings never happen.",
                    nextState = null,
                    mood = Mood.COMFORT
                )
                else -> ScenarioReplyResult(
                    replyText = "Fair — I hear you. Let's keep things simple and honest moving forward${drink?.let { ", maybe with a reset break and some $it" } ?: ""}. Sound fair?",
                    nextState = null,
                    mood = Mood.COMFORT
                )
            }
        } else {
            ScenarioReplyResult(
                replyText = "Air cleared$nameTag. No leftover bad vibe carried forward — we're back in free chat with a fresh slate. 🧡",
                nextState = null,
                mood = Mood.COMFORT
            )
        }
    }

    private fun String.containsAny(vararg tokens: String): Boolean = tokens.any { this.contains(it) }
}
