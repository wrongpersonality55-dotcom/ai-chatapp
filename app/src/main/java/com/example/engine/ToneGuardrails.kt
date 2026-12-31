package com.example.engine

import com.example.data.model.Mood
import com.example.data.model.ReplyLine

data class GuardrailResult(
    val text: String,
    val applied: Boolean,
    val notes: List<String>
)

/**
 * Pure Kotlin anti-mismatch tone guardrails (v7).
 * - Blocks jokes, teasing, hype, and heavy/playful emojis immediately after sad, venting, or anger turns.
 * - Keeps philosophy notes and slice-of-life stories concise so bubbles stay readable like WhatsApp texts.
 */
object ToneGuardrails {

    private val disallowedSensitiveTones = setOf(
        "hyper", "hype", "joke", "jokes", "playful", "teasing", "sarcastic", "roast", "chaos"
    )

    private val jokeTeaseCueRegex = Regex(
        "(?i)\\b(haha+|hehe+|lmao|rofl|jk|just kidding|prank|caught in 4k|drama trophy|roast|clown|banter trophy|chaos mode)\\b"
    )

    private val heavyPlayfulEmojis = listOf(
        "😂", "🤣", "😜", "🤪", "😏", "🔥", "🎉", "🥳", "😎", "😉", "😈", "🤡", "💃", "🕺"
    )

    private val anyEmojiRegex = Regex(
        "[\\uD83C-\\uDBFF\\uDC00-\\uDFFF]+|[\\u2600-\\u27BF]"
    )

    private const val CONCISE_MAX_CHARS = 215

    fun isSensitiveContext(currentMood: Mood, recentMoods: List<Mood>): Boolean {
        val currentHeavy = currentMood == Mood.SAD || currentMood == Mood.ANGRY || currentMood == Mood.ANXIOUS
        val recentHeavy = recentMoods.takeLast(2).any {
            it == Mood.SAD || it == Mood.ANGRY || it == Mood.ANXIOUS
        }
        return currentHeavy || recentHeavy
    }

    fun filterCandidateLines(
        lines: List<ReplyLine>,
        sensitiveContext: Boolean
    ): Pair<List<ReplyLine>, Boolean> {
        if (!sensitiveContext || lines.isEmpty()) return lines to false
        val safe = lines.filterNot { line ->
            line.tone.lowercase() in disallowedSensitiveTones ||
                line.category == Mood.JEALOUSY_TEASING.key ||
                line.category == Mood.CELEBRATION.key ||
                jokeTeaseCueRegex.containsMatchIn(line.text) ||
                heavyPlayfulEmojis.any { line.text.contains(it) }
        }
        return if (safe.isNotEmpty() && safe.size < lines.size) {
            safe to true
        } else if (safe.isNotEmpty()) {
            safe to false
        } else {
            lines to false
        }
    }

    fun sanitizeReply(
        text: String,
        category: Mood,
        userMood: Mood,
        recentMoods: List<Mood>,
        filteredPoolApplied: Boolean = false
    ): GuardrailResult {
        var result = text.trim()
        val notes = mutableListOf<String>()
        if (filteredPoolApplied) {
            notes.add("Blocked jokes/teasing in candidate pool")
        }

        val sensitive = isSensitiveContext(userMood, recentMoods)
        if (sensitive) {
            // 1. Strip playful/heavy emojis right after sad, venting, or anger turns
            var strippedPlayful = false
            for (emoji in heavyPlayfulEmojis) {
                if (result.contains(emoji)) {
                    result = result.replace(emoji, "")
                    strippedPlayful = true
                }
            }
            if (strippedPlayful) {
                notes.add("Stripped heavy/playful emoji after low mood")
            }

            // 2. Cap remaining emojis to at most 1 calm symbol so replies feel grounded
            val matches = anyEmojiRegex.findAll(result).toList()
            if (matches.size > 1) {
                val sb = StringBuilder(result)
                for (i in matches.lastIndex downTo 1) {
                    val range = matches[i].range
                    sb.delete(range.first, range.last + 1)
                }
                result = sb.toString()
                notes.add("Capped emoji density (sensitive tone)")
            }

            // 3. Soften stray laugh/tease phrasing if it leaked in from custom imported shards
            if (jokeTeaseCueRegex.containsMatchIn(result)) {
                result = result.replace(jokeTeaseCueRegex, "")
                notes.add("Removed teasing/joke cue after low mood")
            }
        }

        // 4. Keep philosophy & slice-of-life stories crisp and concise for WhatsApp readability
        if (category == Mood.PHILOSOPHY_NOTES || category == Mood.SLICE_OF_LIFE) {
            val trimmed = keepConcise(result, maxSentences = 2, maxChars = CONCISE_MAX_CHARS)
            if (trimmed != result) {
                result = trimmed
                notes.add("Kept ${category.label.lowercase()} note concise")
            }
        }

        result = result
            .replace(Regex("\\s{2,}"), " ")
            .replace(" ,", ",")
            .replace(" .", ".")
            .trim()

        return GuardrailResult(
            text = result,
            applied = notes.isNotEmpty(),
            notes = notes
        )
    }

    fun isPlayfulReactionBlocked(userMood: Mood, recentMoods: List<Mood>): Boolean {
        return isSensitiveContext(userMood, recentMoods)
    }

    private fun keepConcise(text: String, maxSentences: Int, maxChars: Int): String {
        val clean = text.trim()
        if (clean.contains("||")) {
            val parts = clean.split("||").map { it.trim() }.filter { it.isNotEmpty() }.take(2)
            val rejoined = parts.joinToString(" || ")
            if (rejoined.length <= maxChars) return rejoined
        }

        // Split by sentence-ending punctuation without breaking common abbreviations
        val sentences = Regex("(?<=[.!?])\\s+").split(clean).filter { it.isNotBlank() }
        var candidate = if (sentences.size > maxSentences) {
            sentences.take(maxSentences).joinToString(" ").trim()
        } else {
            clean
        }

        if (candidate.length > maxChars) {
            val cut = candidate.lastIndexOf(' ', maxChars - 1).takeIf { it > 60 } ?: (maxChars - 1)
            candidate = candidate.substring(0, cut).trimEnd(',', ';', ':', '-', ' ') + "…"
        }
        return candidate
    }
}
