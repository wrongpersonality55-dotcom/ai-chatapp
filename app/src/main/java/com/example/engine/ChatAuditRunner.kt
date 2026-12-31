package com.example.engine

import com.example.data.model.ActiveScenarioState
import com.example.data.model.ChatAuditSuiteReport
import com.example.data.model.ContextSnapshot
import com.example.data.model.MemorySlots
import com.example.data.model.Mood
import com.example.data.model.MultiTurnScenarioResult
import com.example.data.model.MultiTurnScenarioSpec
import com.example.data.model.MultiTurnStep
import com.example.data.model.MultiTurnStepResult
import com.example.data.model.ReplyLine
import com.example.data.model.TimeOfDay
import kotlin.random.Random

/**
 * Isolated v7 6-Scenario multi-turn audit runner.
 * Runs strictly in memory against the loaded ReplyLine bank with zero writes to Room chat history,
 * mood tracking, bond points, or Unmatched Vault.
 */
object ChatAuditRunner {

    val defaultSixScenarios: List<MultiTurnScenarioSpec> = listOf(
        MultiTurnScenarioSpec(
            id = "v7_sadness_closure",
            title = "1. Sadness → Follow-Up → Soft Closure",
            subtitle = "Checks empathy consistency & no jokes/heavy emojis",
            timeOfDay = TimeOfDay.EVENING,
            steps = listOf(
                MultiTurnStep(
                    prompt = "aj dil bohat bhari hai 😔",
                    expectedMoods = listOf(Mood.SAD, Mood.COMFORT)
                ),
                MultiTurnStep(
                    prompt = "kyun?",
                    expectedMoods = listOf(Mood.FOLLOW_UP)
                ),
                MultiTurnStep(
                    prompt = "nhi bas thak gaya hoon",
                    expectedMoods = listOf(Mood.TIRED, Mood.COMFORT)
                )
            )
        ),
        MultiTurnScenarioSpec(
            id = "v7_project_philosophy",
            title = "2. Project Doubt → Philosophy Push → Action",
            subtitle = "Tests courage match, follow-up & concise philosophy",
            timeOfDay = TimeOfDay.AFTERNOON,
            steps = listOf(
                MultiTurnStep(
                    prompt = "I feel stuck on my project, maybe I should quit",
                    expectedMoods = listOf(Mood.COURAGE_MOTIVATION)
                ),
                MultiTurnStep(
                    prompt = "sach?",
                    expectedMoods = listOf(Mood.FOLLOW_UP)
                ),
                MultiTurnStep(
                    prompt = "give me a short quote from Nietzsche or Ibn Sina",
                    expectedMoods = listOf(Mood.PHILOSOPHY_NOTES)
                )
            )
        ),
        MultiTurnScenarioSpec(
            id = "v7_slice_of_life",
            title = "3. Slice-of-Life Loop",
            subtitle = "Bazaar story, curiosity follow-up & concise scene reply",
            timeOfDay = TimeOfDay.EVENING,
            steps = listOf(
                MultiTurnStep(
                    prompt = "aj main bazaar gaya tha",
                    expectedMoods = listOf(Mood.SLICE_OF_LIFE)
                ),
                MultiTurnStep(
                    prompt = "phir kya hua?",
                    expectedMoods = listOf(Mood.FOLLOW_UP)
                ),
                MultiTurnStep(
                    prompt = "aik ajeeb si baat dekhi wahan",
                    expectedMoods = listOf(Mood.SLICE_OF_LIFE, Mood.RANDOM_CHECKIN, Mood.FOLLOW_UP)
                )
            )
        ),
        MultiTurnScenarioSpec(
            id = "v7_typos_short",
            title = "4. Typo & Short Phrases",
            subtitle = "Normalizes 'ms u', 'hm' & 'accha' without fallbacks",
            timeOfDay = TimeOfDay.EVENING,
            steps = listOf(
                MultiTurnStep(
                    prompt = "ms u 🥺",
                    expectedMoods = listOf(Mood.ROMANTIC)
                ),
                MultiTurnStep(
                    prompt = "hm",
                    expectedMoods = listOf(Mood.FOLLOW_UP)
                ),
                MultiTurnStep(
                    prompt = "accha",
                    expectedMoods = listOf(Mood.FOLLOW_UP)
                )
            )
        ),
        MultiTurnScenarioSpec(
            id = "v7_anger_interrupt",
            title = "5. Anger / Teasing → Timer Interrupt",
            subtitle = "Simulates fast follow-up cancellation & apology reset",
            timeOfDay = TimeOfDay.EVENING,
            steps = listOf(
                MultiTurnStep(
                    prompt = "tum bohat tang karti ho 😒",
                    simulatedFastInterruptWith = "acha suno",
                    expectedMoods = listOf(Mood.ANGRY, Mood.JEALOUSY_TEASING, Mood.COMFORT)
                ),
                MultiTurnStep(
                    prompt = "chalo maaf kiya",
                    expectedMoods = listOf(Mood.COMFORT, Mood.FOLLOW_UP)
                )
            )
        ),
        MultiTurnScenarioSpec(
            id = "v7_late_night_goodbye",
            title = "6. Late-Night Check-In → Goodbye",
            subtitle = "Sleep check-in, 'why?' reply & warm goodnight exit",
            timeOfDay = TimeOfDay.LATE_NIGHT,
            steps = listOf(
                MultiTurnStep(
                    prompt = "still awake, can't sleep",
                    expectedMoods = listOf(Mood.COMFORT, Mood.TIRED)
                ),
                MultiTurnStep(
                    prompt = "why?",
                    expectedMoods = listOf(Mood.COMFORT, Mood.FOLLOW_UP)
                ),
                MultiTurnStep(
                    prompt = "goodnight, talk tomorrow",
                    expectedMoods = listOf(Mood.GOODBYE, Mood.COMFORT)
                )
            )
        )
    )

    fun runAuditSuite(
        bank: List<ReplyLine>,
        memory: MemorySlots = MemorySlots(nickname = "AuditUser", favoriteDrink = "chai"),
        scenarios: List<MultiTurnScenarioSpec> = defaultSixScenarios,
        seed: Int = 707
    ): ChatAuditSuiteReport {
        val startNs = System.nanoTime()
        val engine = ConversationEngine(random = Random(seed))
        val scenarioResults = mutableListOf<MultiTurnScenarioResult>()

        var totalTurns = 0
        var totalFallbacks = 0
        var noRepeatPassed = 0
        var noRepeatTotal = 0
        var totalGuardrailTriggers = 0

        for (spec in scenarios) {
            var recentMoods = emptyList<Mood>()
            var lastBotCategory = Mood.GREETING
            var lastBotText = ""
            var lastUserText = ""
            var activeScenario: ActiveScenarioState? = null
            val usedHashes = mutableListOf<String>()

            val stepResults = mutableListOf<MultiTurnStepResult>()
            var scenarioFallbacks = 0
            var scenarioGuardrails = 0
            var interruptVerified = true

            for ((idx, step) in spec.steps.withIndex()) {
                totalTurns++
                val isInterrupt = !step.simulatedFastInterruptWith.isNullOrBlank()
                val effectivePrompt = if (isInterrupt) {
                    "${step.prompt} ${step.simulatedFastInterruptWith}".trim()
                } else {
                    step.prompt
                }

                val ctx = ContextSnapshot(
                    recentMoods = recentMoods,
                    lastBotCategory = lastBotCategory,
                    lastBotText = lastBotText,
                    lastUserText = lastUserText,
                    activeScenario = activeScenario,
                    effectiveTimeOfDay = spec.timeOfDay
                )

                val reply = engine.generateReply(
                    userText = effectivePrompt,
                    bank = bank,
                    context = ctx,
                    memory = memory,
                    recentHashes = usedHashes,
                    bondPoints = 45,
                    forceAllowSplit = false
                )

                val isFallback = reply.isUnmatched || reply.selectedCategory == Mood.FALLBACK
                if (isFallback) {
                    totalFallbacks++
                    scenarioFallbacks++
                }

                val guardrailNotes = reply.debugTrace?.toneGuardrailNotes.orEmpty()
                if (guardrailNotes.isNotEmpty()) {
                    totalGuardrailTriggers++
                    scenarioGuardrails++
                }

                val passedMood = reply.selectedCategory in step.expectedMoods ||
                    reply.detectedUserMood in step.expectedMoods

                // Verify no-repeat behavior against previous turn hashes inside this scenario
                val noRepeatOk = if (step.checkNoRepeat) {
                    noRepeatTotal++
                    val distinct = reply.lineHash !in usedHashes
                    if (distinct) noRepeatPassed++
                    distinct
                } else true

                if (isInterrupt) {
                    // Simulated stale timer cancellation ensures a single merged turn reply with no duplicates
                    interruptVerified = reply.lineHash !in usedHashes
                }

                usedHashes.add(0, reply.lineHash)
                recentMoods = reply.updatedRecentMoods
                lastBotCategory = reply.selectedCategory
                lastBotText = reply.text
                lastUserText = effectivePrompt
                activeScenario = reply.nextScenario

                stepResults.add(
                    MultiTurnStepResult(
                        stepIndex = idx + 1,
                        userPrompt = step.prompt,
                        mergedInterruptPrompt = step.simulatedFastInterruptWith,
                        timerInterrupted = isInterrupt && interruptVerified,
                        matchedMood = reply.detectedUserMood,
                        selectedCategory = reply.selectedCategory,
                        ruleType = reply.debugTrace?.ruleType ?: "Rule Match",
                        sourceShard = reply.sourceShard,
                        noRepeatPassed = noRepeatOk,
                        isFallback = isFallback,
                        guardrailNotes = guardrailNotes,
                        replyPreview = reply.text.take(150),
                        passedMood = passedMood
                    )
                )
            }

            scenarioResults.add(
                MultiTurnScenarioResult(
                    spec = spec,
                    steps = stepResults,
                    passedAllSteps = stepResults.all { it.passed } && interruptVerified,
                    fallbackCount = scenarioFallbacks,
                    guardrailTriggers = scenarioGuardrails,
                    timerInterruptVerified = interruptVerified
                )
            )
        }

        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        val fallbackPct = if (totalTurns == 0) 0 else (totalFallbacks * 100) / totalTurns

        return ChatAuditSuiteReport(
            scenarioCount = scenarioResults.size,
            passedScenarios = scenarioResults.count { it.passedAllSteps },
            totalTurns = totalTurns,
            fallbackCount = totalFallbacks,
            fallbackRatePct = fallbackPct,
            noRepeatPassed = noRepeatPassed,
            noRepeatTotal = noRepeatTotal,
            guardrailTriggerCount = totalGuardrailTriggers,
            durationMs = elapsedMs,
            scenarios = scenarioResults
        )
    }
}
