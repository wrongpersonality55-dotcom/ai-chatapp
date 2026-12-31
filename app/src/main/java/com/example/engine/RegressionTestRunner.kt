package com.example.engine

import com.example.data.model.ContextSnapshot
import com.example.data.model.MemorySlots
import com.example.data.model.Mood
import com.example.data.model.RegressionCaseResult
import com.example.data.model.RegressionSuiteReport
import com.example.data.model.RegressionTestCase
import com.example.data.model.ReplyLine
import com.example.data.model.TimeOfDay
import kotlin.random.Random

/**
 * Isolated offline regression & scenario test runner for v6.
 * Runs purely in memory against the loaded ReplyLine bank so normal chat history,
 * mood tracking, bond points, and Unmatched Vault are NEVER polluted.
 */
object RegressionTestRunner {

    val defaultSuite: List<RegressionTestCase> = listOf(
        RegressionTestCase(
            id = "reg_vent",
            label = "Sad / Venting",
            prompt = "feeling so heavy and alone tonight, just want to vent",
            expectedMoods = listOf(Mood.SAD, Mood.COMFORT, Mood.ANXIOUS),
            timeOfDay = TimeOfDay.LATE_NIGHT,
            checkNoRepeat = true
        ),
        RegressionTestCase(
            id = "reg_sad_ur",
            label = "Low Mood (Roman Urdu)",
            prompt = "bht udaas hoon aaj, mood off hai",
            expectedMoods = listOf(Mood.SAD, Mood.COMFORT),
            timeOfDay = TimeOfDay.EVENING
        ),
        RegressionTestCase(
            id = "reg_project",
            label = "Project Doubt",
            prompt = "I feel stuck on my project, need himmat",
            expectedMoods = listOf(Mood.COURAGE_MOTIVATION),
            timeOfDay = TimeOfDay.AFTERNOON,
            checkNoRepeat = true
        ),
        RegressionTestCase(
            id = "reg_phil_en",
            label = "Philosophy (Nietzsche / Ibn Sina)",
            prompt = "Tell me something about Nietzsche or Ibn Sina",
            expectedMoods = listOf(Mood.PHILOSOPHY_NOTES),
            timeOfDay = TimeOfDay.EVENING,
            checkNoRepeat = true
        ),
        RegressionTestCase(
            id = "reg_phil_ur",
            label = "Philosophy (Roman Urdu)",
            prompt = "Socrates aur falsafa pe kuch sunao",
            expectedMoods = listOf(Mood.PHILOSOPHY_NOTES),
            timeOfDay = TimeOfDay.LATE_NIGHT
        ),
        RegressionTestCase(
            id = "reg_bazaar",
            label = "Slice-of-Life: Bazaar",
            prompt = "bazaar gaya tha, barish aur chai ka mausam tha",
            expectedMoods = listOf(Mood.SLICE_OF_LIFE),
            timeOfDay = TimeOfDay.EVENING,
            checkNoRepeat = true
        ),
        RegressionTestCase(
            id = "reg_travel",
            label = "Slice-of-Life: Travel",
            prompt = "overnight train safar window seat stranger",
            expectedMoods = listOf(Mood.SLICE_OF_LIFE),
            timeOfDay = TimeOfDay.EVENING
        ),
        RegressionTestCase(
            id = "reg_followup_why",
            label = "Short Reply: kyun?",
            prompt = "kyun?",
            expectedMoods = listOf(Mood.FOLLOW_UP),
            seedLastBotCategory = Mood.COMFORT,
            seedLastBotText = "Main yahin sun rahi hoon, take your time.",
            seedRecentMoods = listOf(Mood.SAD)
        ),
        RegressionTestCase(
            id = "reg_followup_sach",
            label = "Short Reply: sach?",
            prompt = "sach?",
            expectedMoods = listOf(Mood.FOLLOW_UP),
            seedLastBotCategory = Mood.ROMANTIC,
            seedLastBotText = "Talking to you feels calm.",
            seedRecentMoods = listOf(Mood.ROMANTIC)
        ),
        RegressionTestCase(
            id = "reg_emoji",
            label = "Emoji Only",
            prompt = "😭💔",
            expectedMoods = listOf(Mood.SAD, Mood.SHORT_EMOJI, Mood.COMFORT)
        ),
        RegressionTestCase(
            id = "reg_typo_ur",
            label = "Roman Urdu Typo",
            prompt = "mis u bht",
            expectedMoods = listOf(Mood.ROMANTIC)
        ),
        RegressionTestCase(
            id = "reg_typo_en",
            label = "English Typo",
            prompt = "angery and tirred",
            expectedMoods = listOf(Mood.ANGRY, Mood.TIRED, Mood.COMFORT)
        )
    )

    fun runSuite(
        bank: List<ReplyLine>,
        memory: MemorySlots = MemorySlots(nickname = "TestUser", favoriteDrink = "chai"),
        cases: List<RegressionTestCase> = defaultSuite,
        seed: Int = 2026
    ): RegressionSuiteReport {
        val startNs = System.nanoTime()
        val engine = ConversationEngine(random = Random(seed))
        val results = mutableListOf<RegressionCaseResult>()
        var noRepeatChecksTotal = 0
        var noRepeatChecksPassed = 0

        for (tc in cases) {
            val ctx = ContextSnapshot(
                recentMoods = tc.seedRecentMoods,
                lastBotCategory = tc.seedLastBotCategory ?: Mood.GREETING,
                lastBotText = tc.seedLastBotText,
                effectiveTimeOfDay = tc.timeOfDay
            )
            val first = engine.generateReply(
                userText = tc.prompt,
                bank = bank,
                context = ctx,
                memory = memory,
                recentHashes = emptyList(),
                bondPoints = 45,
                forceAllowSplit = false
            )

            val passedMood = first.selectedCategory in tc.expectedMoods ||
                first.detectedUserMood in tc.expectedMoods

            val isFallback = first.isUnmatched || first.selectedCategory == Mood.FALLBACK

            var passedNoRepeat = true
            if (tc.checkNoRepeat) {
                noRepeatChecksTotal++
                val poolSize = bank.count { it.category == first.selectedCategory.key }
                if (poolSize >= 2) {
                    val second = engine.generateReply(
                        userText = tc.prompt,
                        bank = bank,
                        context = ctx,
                        memory = memory,
                        recentHashes = listOf(first.lineHash),
                        bondPoints = 45,
                        forceAllowSplit = false
                    )
                    passedNoRepeat = second.lineHash != first.lineHash
                }
                if (passedNoRepeat) noRepeatChecksPassed++
            }

            results.add(
                RegressionCaseResult(
                    testCase = tc,
                    matchedMood = first.detectedUserMood,
                    selectedCategory = first.selectedCategory,
                    ruleType = first.debugTrace?.ruleType ?: "Rule Match",
                    score = first.debugTrace?.matchScore ?: 0,
                    sourceShard = first.sourceShard,
                    passedMood = passedMood,
                    passedNoRepeat = passedNoRepeat,
                    isFallback = isFallback,
                    replyPreview = first.text.take(120)
                )
            )
        }

        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        val passedCount = results.count { it.passed }
        val fallbackCount = results.count { it.isFallback }
        val fallbackPct = if (results.isEmpty()) 0 else (fallbackCount * 100) / results.size

        return RegressionSuiteReport(
            totalCases = results.size,
            passedCount = passedCount,
            fallbackCount = fallbackCount,
            fallbackRatePct = fallbackPct,
            noRepeatChecksPassed = noRepeatChecksPassed,
            noRepeatChecksTotal = noRepeatChecksTotal,
            durationMs = elapsedMs,
            results = results
        )
    }
}
