package com.example.engine

import com.example.data.model.BubbleFeedback
import com.example.data.model.ChatMessage
import com.example.data.model.MessageSender
import com.example.data.model.MoodStat
import com.example.data.model.TranscriptAuditSummary

/**
 * Pure Kotlin 20–50 message transcript checker (v7).
 * Summarizes mood distribution, fallback rate, and inline Good / Off-Tone feedback counts.
 */
object TranscriptAuditAnalyzer {

    fun analyze(
        messages: List<ChatMessage>,
        windowSize: Int = 30,
        queuedReviewCount: Int = 0
    ): TranscriptAuditSummary {
        val safeWindow = windowSize.coerceIn(20, 50)
        val slice = messages
            .filter { it.sender != MessageSender.SYSTEM }
            .takeLast(safeWindow)

        val userCount = slice.count { it.sender == MessageSender.USER }
        val botMessages = slice.filter { it.sender == MessageSender.BOT }
        val botCount = botMessages.size

        val fallbackCount = botMessages.count { msg ->
            msg.moodTag.equals("Fallback", ignoreCase = true) ||
                msg.moodTag.equals("Neutral", ignoreCase = true)
        }
        val fallbackPct = if (botCount == 0) 0 else (fallbackCount * 100) / botCount

        val goodCount = botMessages.count { it.feedbackStatus == BubbleFeedback.GOOD }
        val offToneMsgs = botMessages.filter { it.feedbackStatus == BubbleFeedback.OFF_TONE }

        val moodCounts = mutableMapOf<String, Int>()
        for (msg in botMessages) {
            val label = msg.moodTag?.trim()?.takeIf { it.isNotEmpty() } ?: "Untagged"
            moodCounts[label] = (moodCounts[label] ?: 0) + 1
        }

        val moodStats = moodCounts.entries
            .sortedByDescending { it.value }
            .map { (label, count) ->
                MoodStat(
                    moodLabel = label,
                    count = count,
                    sharePct = if (botCount == 0) 0 else (count * 100) / botCount
                )
            }

        return TranscriptAuditSummary(
            windowRequested = safeWindow,
            totalAudited = slice.size,
            userMessages = userCount,
            botMessages = botCount,
            fallbackCount = fallbackCount,
            fallbackRatePct = fallbackPct,
            goodCount = goodCount,
            offToneCount = offToneMsgs.size,
            queuedReviewCount = queuedReviewCount,
            moodDistribution = moodStats,
            recentOffTonePreviews = offToneMsgs.takeLast(5).map { it.text.take(90) }
        )
    }
}
