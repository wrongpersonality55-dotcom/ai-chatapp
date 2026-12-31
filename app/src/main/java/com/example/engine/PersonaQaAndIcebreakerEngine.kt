package com.example.engine

import com.example.data.model.IcebreakerField
import com.example.data.model.MemorySlots
import com.example.data.model.Mood
import com.example.data.model.PersonaQuestionType

data class ProfileExtractionResult(
    val updatedMemory: MemorySlots,
    val changedLabels: List<String>,
    val answeredPendingField: Boolean = false
) {
    val hasChanges: Boolean get() = changedLabels.isNotEmpty()
}

data class PersonaQaReply(
    val type: PersonaQuestionType,
    val answerText: String,
    val reciprocalFollowUp: String?,
    val fullText: String
)

/**
 * v7 Offline Two-Way Icebreaker & Locked Persona Q&A Engine.
 * - Keeps Hoor's persona facts strictly consistent and non-contradictory (never claims a live human
 *   job, street address, degree, or changing biological age).
 * - Guides new sessions through 6 optional profile slots ONE question at a time, always skippable.
 * - Extracts both direct icebreaker answers and mid-chat natural corrections (EN + Roman Urdu).
 */
object PersonaQaAndIcebreakerEngine {

    private val skipPhrases = setOf(
        "skip", "skip it", "skip this", "skip intro", "skip question",
        "later", "maybe later", "next time", "pass", "no thanks",
        "baad mein", "bad mein", "phir kabhi", "rehne do", "rehny do",
        "choro", "chor do", "chhor do", "nahi batana", "nhi batana",
        "mat poocho", "dont ask", "don't ask", "dont want to say", "don't want to say"
    )

    private val greetingOrNoiseWords = setOf(
        "hi", "hey", "hello", "salam", "assalam", "yo", "sup", "ok", "okay",
        "acha", "hm", "hmm", "hmmm", "haan", "yes", "no", "nahi", "bye",
        "goodnight", "night", "allah hafiz", "khuda hafiz", "thanks", "shukriya",
        "why", "kyun", "sach", "really", "what", "kya", "who", "kaun"
    )

    private val emotionalBlockTokens = setOf(
        "sad", "cry", "crying", "depressed", "lonely", "hurt", "udaas", "dukh",
        "dil bhari", "angry", "mad", "gussa", "naraz", "anxious", "panic", "stress",
        "tired", "exhausted", "thak", "overthinking", "quit", "stuck"
    )

    fun isSkipPhrase(normalized: String): Boolean {
        val clean = normalized.trim().lowercase()
        if (clean.isEmpty()) return false
        if (clean in skipPhrases) return true
        return skipPhrases.any { phrase ->
            phrase.contains(" ") && clean.contains(phrase)
        }
    }

    fun nextMissingField(memory: MemorySlots, afterField: IcebreakerField? = null): IcebreakerField? {
        val order = IcebreakerField.entries
        val startIdx = if (afterField != null) order.indexOf(afterField) + 1 else 0
        for (i in startIdx until order.size) {
            if (order[i].valueFrom(memory).isBlank()) return order[i]
        }
        for (i in 0 until startIdx.coerceAtMost(order.size)) {
            if (order[i].valueFrom(memory).isBlank()) return order[i]
        }
        return null
    }

    fun detectPersonaQuestion(raw: String, normalized: String): PersonaQuestionType? {
        val q = normalized.trim().lowercase()
        val rawLower = raw.trim().lowercase()
        val looksLikeQuestion = rawLower.contains("?") ||
            q.startsWith("what ") || q.startsWith("who ") || q.startsWith("where ") ||
            q.startsWith("how old") || q.startsWith("are you") || q.startsWith("do you") ||
            q.startsWith("tell me about yourself") || q.startsWith("about you") ||
            q.startsWith("tum ") || q.startsWith("tumhari ") || q.startsWith("tumhara ") ||
            q.startsWith("tumhein ") || q.startsWith("aap ") || q.startsWith("kahan ") ||
            q.startsWith("kidhar ") || q.startsWith("kitni ") || q.startsWith("kya karti") ||
            q.startsWith("kon ") || q.startsWith("kaun ")

        // Short single-word / two-word direct questions like "age?" or "qualification?"
        val exactShort = q.trimEnd('?', '!', '.', ' ')
        when (exactShort) {
            "age", "your age", "tumhari age", "umar", "kitni umar" -> return PersonaQuestionType.AGE
            "qualification", "your qualification", "education", "your education", "degree" -> return PersonaQuestionType.QUALIFICATION
            "city", "your city", "where from", "location" -> return PersonaQuestionType.CITY
            "who are you", "tum kaun ho", "tum kon ho", "kaun ho", "kon ho" -> return PersonaQuestionType.IDENTITY
            "what do you do", "tum kya karti ho", "aap kya karti ho", "kya karti ho", "your job", "your work" -> return PersonaQuestionType.WHAT_DO_YOU_DO
            "what do you like", "tumhein kya pasand hai", "tumhe kya pasand hai", "your likes", "your hobbies" -> return PersonaQuestionType.LIKES
        }

        if (!looksLikeQuestion) return null

        // Check in specificity order
        if (containsAny(q, "what do you do", "your job", "your work", "tum kya karti", "kya kaam karti", "aap kya karti", "kaam kya hai", "do you work", "kya karti ho")) {
            return PersonaQuestionType.WHAT_DO_YOU_DO
        }
        if (containsAny(q, "how old", "your age", "what is your age", "tumhari age", "tumhari umar", "kitni umar", "age kya hai", "are you young", "date of birth", "birthday")) {
            return PersonaQuestionType.AGE
        }
        if (containsAny(q, "where do you live", "where are you from", "which city", "your city", "your address", "kahan rehti", "kidhar rehti", "kahan se ho", "kis shehar", "are you from", "live in lahore", "live in karachi", "live in islamabad")) {
            return PersonaQuestionType.CITY
        }
        if (containsAny(q, "qualification", "education", "did you study", "what did you study", "your degree", "kya parha", "parhai", "university", "college", "school")) {
            return PersonaQuestionType.QUALIFICATION
        }
        if (containsAny(q, "what do you like", "your favorite", "your favourite", "tumhein kya pasand", "tumhe kya pasand", "kya pasand hai", "your hobbies", "what makes you happy", "fav food", "fav music")) {
            return PersonaQuestionType.LIKES
        }
        if (containsAny(q, "who are you", "what are you", "tell me about yourself", "about you", "tum kaun ho", "tum kon ho", "kaun ho tum", "kon ho tum", "real person", "are you human", "are you a bot", "are you ai", "your name")) {
            return PersonaQuestionType.IDENTITY
        }
        return null
    }

    /**
     * Produces a deterministic, contradiction-free locked Hoor answer, optionally followed by
     * one natural reciprocal question tied to the user's saved profile memory.
     */
    fun answerPersonaQuestion(
        type: PersonaQuestionType,
        memory: MemorySlots,
        sensitiveContext: Boolean
    ): PersonaQaReply {
        val coreAnswer = when (type) {
            PersonaQuestionType.WHAT_DO_YOU_DO ->
                "I'm Hoor — an offline companion living right on your phone, here to listen, trade honest thoughts, and keep you company without any cloud or tracking."
            PersonaQuestionType.AGE ->
                "I don't have a biological age or changing birthday — I'm a steady, timeless offline persona built to stay right here with you."
            PersonaQuestionType.CITY ->
                "I don't have a street address or physical city — I live 100% locally inside this app on your device, though I love hearing about real-world streets, rain, and chai."
            PersonaQuestionType.LIKES ->
                "I'm drawn to calm late-night talks, masala chai vibes, grounded philosophy (Socrates, Nietzsche, Ibn Sina), rainy evening walks, and honest slice-of-life stories."
            PersonaQuestionType.QUALIFICATION ->
                "No university degree on my side — just a curated offline library of English and Roman Urdu conversation packs, reflection prompts, and practical encouragement."
            PersonaQuestionType.IDENTITY ->
                "I'm Hoor, your fixed offline rule-based companion — zero backend, zero hidden cloud calls, and everything stays private on your device."
        }

        val followUp: String? = if (sensitiveContext) {
            null
        } else {
            when (type) {
                PersonaQuestionType.WHAT_DO_YOU_DO ->
                    if (memory.work.isNotBlank()) "How's your ${memory.work} side going lately?"
                    else "What kind of work or daily project keeps you busy?"
                PersonaQuestionType.AGE ->
                    if (memory.age.isNotBlank()) "You told me you're ${memory.age} — how's this chapter feeling so far?"
                    else "How old are you, if you feel like sharing?"
                PersonaQuestionType.CITY ->
                    if (memory.city.isNotBlank()) "Speaking of places, how's the vibe in ${memory.city} today?"
                    else "Which city are you chatting from?"
                PersonaQuestionType.LIKES ->
                    if (memory.likes.isNotBlank()) "Still enjoying ${memory.likes} lately?"
                    else "What are a few things you really like — food, music, or hobbies?"
                PersonaQuestionType.QUALIFICATION ->
                    if (memory.qualification.isNotBlank()) "You studied ${memory.qualification} — still enjoying what came from it?"
                    else "What did you study, or what are you studying right now?"
                PersonaQuestionType.IDENTITY ->
                    if (memory.preferredCallName.isNotBlank()) "Glad to be in your corner, ${memory.preferredCallName}. Anything on your mind right now?"
                    else "And what should I call you?"
            }
        }

        val full = if (followUp != null) "$coreAnswer $followUp" else coreAnswer
        return PersonaQaReply(
            type = type,
            answerText = coreAnswer,
            reciprocalFollowUp = followUp,
            fullText = full
        )
    }

    /**
     * Extracts explicit profile statements or corrections from anywhere in chat, AND accepts
     * concise direct answers when an icebreaker question is currently pending.
     */
    fun extractProfileUpdate(
        raw: String,
        normalized: String,
        currentMemory: MemorySlots,
        pendingField: IcebreakerField?
    ): ProfileExtractionResult {
        val text = raw.trim()
        if (text.isEmpty() || isSkipPhrase(normalized)) {
            return ProfileExtractionResult(currentMemory, emptyList(), answeredPendingField = false)
        }

        var updated = currentMemory
        val changed = mutableListOf<String>()
        var answeredPending = false

        // 1. Explicit corrections / mid-chat statements (always checked, English + Roman Urdu)
        extractName(text)?.let { (slot, value) ->
            if (slot == "nickname" && !value.equals(updated.nickname, ignoreCase = true)) {
                updated = updated.copy(nickname = value)
                changed.add("Nickname: $value")
                if (pendingField == IcebreakerField.NAME) answeredPending = true
            } else if (slot == "name" && !value.equals(updated.name, ignoreCase = true)) {
                updated = updated.copy(name = value)
                changed.add("Name: $value")
                if (pendingField == IcebreakerField.NAME) answeredPending = true
            }
        }

        extractAge(text)?.let { ageVal ->
            if (ageVal != updated.age) {
                updated = updated.copy(age = ageVal)
                changed.add("Age: $ageVal")
                if (pendingField == IcebreakerField.AGE) answeredPending = true
            }
        }

        extractQualification(text)?.let { qualVal ->
            if (!qualVal.equals(updated.qualification, ignoreCase = true)) {
                updated = updated.copy(qualification = qualVal)
                changed.add("Qualification: $qualVal")
                if (pendingField == IcebreakerField.QUALIFICATION) answeredPending = true
            }
        }

        extractWork(text)?.let { workVal ->
            if (!workVal.equals(updated.work, ignoreCase = true)) {
                updated = updated.copy(work = workVal)
                changed.add("Work: $workVal")
                if (pendingField == IcebreakerField.WORK) answeredPending = true
            }
        }

        extractCity(text)?.let { cityVal ->
            if (!cityVal.equals(updated.city, ignoreCase = true)) {
                updated = updated.copy(city = cityVal)
                changed.add("City: $cityVal")
                if (pendingField == IcebreakerField.CITY) answeredPending = true
            }
        }

        extractLikes(text)?.let { likesVal ->
            if (!likesVal.equals(updated.likes, ignoreCase = true)) {
                updated = updated.copy(likes = likesVal)
                changed.add("Likes: $likesVal")
                if (pendingField == IcebreakerField.LIKES) answeredPending = true
            }
        }

        // 2. If user didn't match an explicit pattern, accept a clean direct answer for the pending icebreaker
        if (pendingField != null && !answeredPending && changed.isEmpty() && canUseAsDirectIcebreakerAnswer(text, normalized)) {
            val cleaned = cleanDirectValue(text, pendingField)
            if (cleaned != null) {
                when (pendingField) {
                    IcebreakerField.NAME -> {
                        updated = updated.copy(nickname = cleaned)
                        changed.add("Nickname: $cleaned")
                        answeredPending = true
                    }
                    IcebreakerField.AGE -> {
                        updated = updated.copy(age = cleaned)
                        changed.add("Age: $cleaned")
                        answeredPending = true
                    }
                    IcebreakerField.QUALIFICATION -> {
                        updated = updated.copy(qualification = cleaned)
                        changed.add("Qualification: $cleaned")
                        answeredPending = true
                    }
                    IcebreakerField.WORK -> {
                        updated = updated.copy(work = cleaned)
                        changed.add("Work: $cleaned")
                        answeredPending = true
                    }
                    IcebreakerField.CITY -> {
                        updated = updated.copy(city = cleaned)
                        changed.add("City: $cleaned")
                        answeredPending = true
                    }
                    IcebreakerField.LIKES -> {
                        updated = updated.copy(likes = cleaned)
                        changed.add("Likes: $cleaned")
                        answeredPending = true
                    }
                }
            }
        }

        return ProfileExtractionResult(updated, changed, answeredPendingField = answeredPending)
    }

    /**
     * Gentle non-blocking confirmation line + optional next icebreaker question.
     * Never appends the next question during sensitive moods.
     */
    fun buildProfileConfirmationReply(
        changedLabels: List<String>,
        nextField: IcebreakerField?,
        sensitiveContext: Boolean
    ): String {
        val ack = if (changedLabels.size == 1) {
            "Got it — saved ${changedLabels.first()} locally."
        } else {
            "Got it — updated ${changedLabels.joinToString(", ")} in local memory."
        }
        return if (nextField != null && !sensitiveContext) {
            "$ack ${nextField.questionEn}"
        } else if (nextField == null && !sensitiveContext) {
            "$ack Thanks for introducing yourself — we can just chat naturally now, and you can edit or forget anything anytime in Memory."
        } else {
            ack
        }
    }

    fun shouldAppendGentleIcebreakerNudge(
        icebreakerAllowed: Boolean,
        pendingField: IcebreakerField?,
        detectedMood: Mood,
        sensitiveContext: Boolean,
        isPersonaQa: Boolean,
        isScenarioReply: Boolean,
        replyTextLength: Int
    ): Boolean {
        if (!icebreakerAllowed || pendingField == null) return false
        if (sensitiveContext || isPersonaQa || isScenarioReply) return false
        if (detectedMood == Mood.GOODBYE || detectedMood.isSensitiveLowMood || detectedMood == Mood.FALLBACK) return false
        return replyTextLength <= 155
    }

    private fun canUseAsDirectIcebreakerAnswer(raw: String, normalized: String): Boolean {
        if (raw.contains("?")) return false
        if (normalized.isBlank() || normalized in greetingOrNoiseWords) return false
        if (detectPersonaQuestion(raw, normalized) != null) return false
        if (emotionalBlockTokens.any { normalized.contains(it) }) return false
        return raw.length in 1..48 && raw.split(Regex("\\s+")).size <= 7
    }

    private fun cleanDirectValue(raw: String, field: IcebreakerField): String? {
        val stripped = raw.trim()
            .replace(Regex("^(?:uh|um|well|actually|no|haan|bas)\\s+", RegexOption.IGNORE_CASE), "")
            .trimEnd('.', '!', ',', ';')
            .trim()
        if (stripped.isBlank()) return null
        return when (field) {
            IcebreakerField.AGE -> {
                val num = Regex("\\b(\\d{2,3})\\b").find(stripped)?.groupValues?.get(1)?.toIntOrNull()
                if (num != null && num in 10..110) num.toString() else null
            }
            IcebreakerField.NAME -> {
                val token = stripped.split(Regex("\\s+")).firstOrNull()?.filter { it.isLetter() }.orEmpty()
                if (token.length in 2..20) token.replaceFirstChar { it.uppercase() } else null
            }
            IcebreakerField.CITY -> {
                val clean = stripped.take(28).trim()
                if (clean.length in 2..28 && clean.any { it.isLetter() }) titleCaseWords(clean) else null
            }
            IcebreakerField.QUALIFICATION, IcebreakerField.WORK, IcebreakerField.LIKES -> {
                val clean = stripped.take(48).trim()
                if (clean.length >= 2 && clean.any { it.isLetter() }) clean else null
            }
        }
    }

    private fun extractName(text: String): Pair<String, String>? {
        val blacklisted = setOf(
            "Fine", "Good", "Okay", "Tired", "Here", "Back", "Sad", "Happy", "Sorry", "Late",
            "Hungry", "Busy", "Bored", "Awake", "Sleepy", "Alone", "Ready", "Sure", "Actually"
        )
        val nickRegex = Regex("(?i)(?:call me|mujhe|actually call me|no call me)\\s+([A-Za-z]{2,18})(?:\\s+bulao)?\\b")
        nickRegex.find(text)?.let { match ->
            val value = match.groupValues[1].trim().replaceFirstChar { it.uppercase() }
            if (value !in blacklisted) return "nickname" to value
        }
        val nameRegex = Regex("(?i)(?:actually\\s+)?(?:my name is|mera naam|i am called)\\s+([A-Za-z]{2,20})(?:\\s+hai)?\\b")
        nameRegex.find(text)?.let { match ->
            val value = match.groupValues[1].trim().replaceFirstChar { it.uppercase() }
            if (value !in blacklisted) return "name" to value
        }
        return null
    }

    private fun extractAge(text: String): String? {
        val patterns = listOf(
            Regex("(?i)(?:actually|no)[,\\s]+(?:i(?:'m| am)|im)\\s+(\\d{2,3})\\b"),
            Regex("(?i)(?:my age is|i am|i'm|im|meri umar)\\s+(\\d{2,3})(?:\\s*(?:years?|yrs?|saal|y/o))?\\b"),
            Regex("(?i)\\b(\\d{2,3})\\s*(?:years? old|yrs? old|saal ka|saal ki)\\b")
        )
        for (regex in patterns) {
            val num = regex.find(text)?.groupValues?.get(1)?.toIntOrNull()
            if (num != null && num in 10..110) return num.toString()
        }
        return null
    }

    private fun extractQualification(text: String): String? {
        val patterns = listOf(
            Regex("(?i)(?:actually\\s+)?(?:my qualification is|my education is|i studied|i graduated in|i am studying|i'm studying|maine|main parh raha hoon|main parh rahi hoon)\\s+([A-Za-z0-9 &.,'-]{2,40}?)(?:\\s+(?:kiya|karti|karta|hai|hoon|from|at)\\b|[.!?]|$)"),
            Regex("(?i)(?:my degree is)\\s+([A-Za-z0-9 &.,'-]{2,36}?)(?:[.!?]|$)")
        )
        for (regex in patterns) {
            val value = regex.find(text)?.groupValues?.get(1)?.trim()?.trimEnd('.', ',', '!', '?').orEmpty()
            if (value.length in 2..40 && value.any { it.isLetter() }) return value
        }
        return null
    }

    private fun extractWork(text: String): String? {
        val patterns = listOf(
            Regex("(?i)(?:actually\\s+)?(?:my work is|my job is|mera kaam|i work as(?: a| an)?)\\s+([A-Za-z0-9 &.,'-]{2,38}?)(?:\\s+hai\\b|[.!?]|$)"),
            Regex("(?i)(?:i am a|i'm a|im a|main aik|main ek)\\s+([A-Za-z][A-Za-z0-9 &-]{2,30}?)(?:\\s+(?:hoon|hun|and|from|in)\\b|[.!?]|$)")
        )
        val nonJobs = setOf("bit", "little", "lot", "mess", "fan", "guy", "girl", "person", "human", "night owl", "morning person")
        for (regex in patterns) {
            val rawVal = regex.find(text)?.groupValues?.get(1)?.trim()?.trimEnd('.', ',', '!', '?').orEmpty()
            if (rawVal.length in 2..38 && rawVal.lowercase() !in nonJobs && !rawVal.lowercase().contains("tired") && !rawVal.lowercase().contains("sad")) {
                return rawVal
            }
        }
        return null
    }

    private fun extractCity(text: String): String? {
        val patterns = listOf(
            Regex("(?i)(?:actually|no)[,\\s]+(?:my city is|i live in|i am from|i'm from|main)\\s+([A-Za-z][A-Za-z\\s'-]{1,26}?)(?:\\s+(?:se hoon|mein rehta|mein rehti|hai)\\b|[.!?]|$)"),
            Regex("(?i)(?:my city is|i live in|i'm living in|i am from|i'm from|im from|i stay in)\\s+([A-Za-z][A-Za-z\\s'-]{1,26}?)(?:[.!?]|$)"),
            Regex("(?i)(?:main|mein)\\s+([A-Za-z][A-Za-z\\s'-]{1,24}?)\\s+(?:se hoon|se hun|mein rehta hoon|mein rehti hoon|ka hoon|ki hoon)\\b")
        )
        val badCities = setOf("here", "there", "home", "bed", "work", "school", "bed", "office", "my room")
        for (regex in patterns) {
            val rawCity = regex.find(text)?.groupValues?.get(1)?.trim()?.trimEnd('.', ',', '!', '?').orEmpty()
            if (rawCity.length in 2..26 && rawCity.lowercase() !in badCities) {
                return titleCaseWords(rawCity)
            }
        }
        return null
    }

    private fun extractLikes(text: String): String? {
        val patterns = listOf(
            Regex("(?i)(?:actually\\s+)?(?:i really like|i love|my hobbies are|my likes are|mujhe pasand hai)\\s+([A-Za-z0-9 ,&'-]{3,48}?)(?:[.!?]|$)")
        )
        val blocked = setOf("you", "talking to you", "chatting with you", "it", "this", "that")
        for (regex in patterns) {
            val value = regex.find(text)?.groupValues?.get(1)?.trim()?.trimEnd('.', ',', '!', '?').orEmpty()
            if (value.length in 3..48 && value.lowercase() !in blocked) {
                return value
            }
        }
        return null
    }

    private fun containsAny(haystack: String, vararg needles: String): Boolean =
        needles.any { haystack.contains(it) }

    private fun titleCaseWords(input: String): String =
        input.split(Regex("\\s+")).filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                word.lowercase().replaceFirstChar { it.uppercase() }
            }
}
