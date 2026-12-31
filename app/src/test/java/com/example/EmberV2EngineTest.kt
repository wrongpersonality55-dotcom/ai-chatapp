package com.example

import com.example.data.bank.DefaultLineBank
import com.example.data.bank.ShardJsonCodec
import com.example.data.model.ContextSnapshot
import com.example.data.model.MemorySlots
import com.example.data.model.Mood
import com.example.data.model.ScenarioId
import com.example.data.model.TimeOfDay
import com.example.engine.ConversationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class EmberV2EngineTest {

    private val bank = DefaultLineBank.buildAll()
    private val engine = ConversationEngine(random = Random(42))

    @Test
    fun followUpHandlesRomanUrduAndEnglishContext() {
        val context = ContextSnapshot(
            recentMoods = listOf(Mood.SAD),
            lastBotCategory = Mood.COMFORT,
            lastBotText = "I'm right here with you, don't carry it alone.",
            effectiveTimeOfDay = TimeOfDay.LATE_NIGHT
        )

        val replyWhy = engine.generateReply("kyun?", bank, context, MemorySlots(), emptyList())
        assertTrue(replyWhy.isFollowUp)
        assertEquals(Mood.FOLLOW_UP, replyWhy.selectedCategory)

        val replySach = engine.generateReply("sach?", bank, context, MemorySlots(), emptyList())
        assertTrue(replySach.isFollowUp)

        val replyReally = engine.generateReply("really?", bank, context, MemorySlots(), emptyList())
        assertTrue(replyReally.isFollowUp)
    }

    @Test
    fun moodConsistencyGuardAvoidsSuddenTeasingAfterAngerOrSadness() {
        val context = ContextSnapshot(
            recentMoods = listOf(Mood.ANGRY, Mood.SAD),
            lastBotCategory = Mood.COMFORT,
            lastBotText = "Take a slow breath.",
            effectiveTimeOfDay = TimeOfDay.EVENING
        )

        val reply = engine.generateReply("whatever", bank, context, MemorySlots(), emptyList())
        assertEquals(Mood.COMFORT, reply.selectedCategory)
    }

    @Test
    fun miniScenarioAdvancesAndExitsCleanlyAfterThreeTurns() {
        val memory = MemorySlots(nickname = "Ash", favoriteDrink = "chai")
        val initial = ContextSnapshot(effectiveTimeOfDay = TimeOfDay.LATE_NIGHT)

        val turn1 = engine.startScenarioDirectly(ScenarioId.LATE_NIGHT_CHECKIN, memory, initial)
        assertNotNull(turn1.nextScenario)
        assertEquals(1, turn1.nextScenario?.turn)

        val turn2 = engine.generateReply(
            "just overthinking everything tonight",
            bank,
            initial.copy(activeScenario = turn1.nextScenario),
            memory,
            emptyList()
        )
        assertNotNull(turn2.nextScenario)
        assertEquals(2, turn2.nextScenario?.turn)

        val turn3 = engine.generateReply(
            "okay I'll rest soon",
            bank,
            initial.copy(activeScenario = turn2.nextScenario),
            memory,
            emptyList()
        )
        assertNull(turn3.nextScenario)
        assertTrue(turn3.scenarioCompleted)
    }

    @Test
    fun shardJsonCodecSupportsAllFormatsAndDeduplicates() {
        val legacyMapJson = """
            {
              "comfort": ["Take a deep breath.", "take a deep breath!"],
              "celebrations": ["Mubarak ho!"]
            }
        """.trimIndent()
        val parsedMap = ShardJsonCodec.parse(legacyMapJson, "legacy_pack")
        assertEquals(2, parsedMap.lines.size) // duplicate normalized line skipped

        val wrapperJson = """
            {
              "version": 1,
              "shard": "my_v1_lines",
              "lines": [
                {"reply": "Aram se so ja", "tag": "goodbyes", "time": "late_night"},
                "Simple raw string line"
              ]
            }
        """.trimIndent()
        val parsedWrapper = ShardJsonCodec.parse(wrapperJson, "fallback")
        assertEquals("my_v1_lines", parsedWrapper.shardName)
        assertEquals(2, parsedWrapper.lines.size)
        assertEquals("goodbyes", parsedWrapper.lines[0].category)
        assertEquals("late_night", parsedWrapper.lines[0].timeOfDay)

        val exported = ShardJsonCodec.exportToJson(parsedWrapper.lines, "backup")
        val reimported = ShardJsonCodec.parse(exported, "reimport")
        assertEquals(2, reimported.lines.size)
        assertFalse(reimported.lines.any { it.text.isBlank() })
    }

    @Test
    fun memoryHintExtractionAndTemplateWeavingWork() {
        val hint = engine.detectMemoryHint("call me Zoya", MemorySlots())
        assertNotNull(hint)
        assertEquals("nickname", hint?.slot)
        assertEquals("Zoya", hint?.value)

        val woven = engine.weaveMemory(
            "Hey {nick}, grab some {drink}!",
            MemorySlots(nickname = "Zoya", favoriteDrink = "iced chai")
        )
        assertEquals("Hey Zoya, grab some iced chai!", woven)
    }

    @Test
    fun v3FuzzyNormalizerHandlesRomanUrduVariantsAndTypos() {
        val norm1 = engine.normalizeInput("mis u bht")
        assertTrue(norm1.contains("miss you"))
        assertTrue(norm1.contains("bohot"))

        val norm2 = engine.normalizeInput("achaa q?")
        assertEquals("acha kyun", norm2)

        val norm3 = engine.normalizeInput("nhi yar angery")
        assertTrue(norm3.contains("nahi"))
        assertTrue(norm3.contains("angry"))

        val typoTrace = engine.debugMatch(
            testPhrase = "borred right now",
            bank = bank,
            context = ContextSnapshot(effectiveTimeOfDay = TimeOfDay.EVENING),
            memory = MemorySlots(),
            recentHashes = emptyList(),
            bondPoints = 50
        )
        assertEquals(Mood.RANDOM_CHECKIN, typoTrace.matchedMood)
        assertTrue(typoTrace.matchScore > 0)
    }

    @Test
    fun v3MultiBubbleSplitAndEmojiReactionsWork() {
        val explicit = engine.splitIntoBubbles("First short text || Second follow-up text", allowRandomSplit = false)
        assertEquals(2, explicit.size)
        assertEquals("First short text", explicit[0])
        assertEquals("Second follow-up text", explicit[1])

        val reactionLove = engine.pickUserReaction("miss you so much ❤️", "miss you so much", Mood.ROMANTIC, 0f)
        assertEquals("❤️", reactionLove)

        val reactionLaugh = engine.pickUserReaction("lmao 😂", "lmao", Mood.HAPPY, 0f)
        assertEquals("😂", reactionLaugh)
    }

    @Test
    fun v3ReturnCheckInReferencesTimeGapStreakAndLastMood() {
        val msg = engine.buildReturnCheckIn(
            elapsedMillis = 26L * 60L * 60L * 1000L,
            lastMood = Mood.TIRED,
            dailyStreak = 4,
            timeOfDay = TimeOfDay.EVENING,
            memory = MemorySlots(nickname = "Ash"),
            bondPoints = 95
        )
        assertTrue(msg.contains("Ash"))
        assertTrue(msg.contains("rest", ignoreCase = true))
        assertTrue(msg.contains("Day 4 streak"))
    }

    @Test
    fun v4DataHygieneFlagsBrokenEntriesAndExportsUnmatchedVault() {
        val messyJson = """
            [
              "   ",
              null,
              12345,
              {"category": "comfort"},
              {"text": "Valid comfort line", "category": "comfort"},
              {"text": "valid comfort line!", "category": "comfort"}
            ]
        """.trimIndent()
        val parsed = ShardJsonCodec.parse(messyJson, "messy_shard")
        assertEquals(1, parsed.lines.size)
        assertEquals(4, parsed.invalidSkipped)
        assertTrue(parsed.brokenSamples.isNotEmpty())

        val vaultJson = ShardJsonCodec.exportUnmatchedVaultToJson(
            listOf(
                com.example.data.model.UnmatchedPhrase(
                    id = 1,
                    phrase = "kya matlab scene off",
                    normalized = "kya matlab scene off",
                    hitCount = 3,
                    timeOfDay = "late_night"
                )
            )
        )
        assertTrue(vaultJson.contains("kya matlab scene off"))
        assertTrue(vaultJson.contains("suggestedReplyTemplate"))
    }

    @Test
    fun v4PaceModeCompatibilityAndQuoteUnmatchedFlags() {
        assertEquals(com.example.data.model.DelaySpeed.NATURAL, com.example.data.model.DelaySpeed.fromStorage("REALISTIC"))
        assertEquals(com.example.data.model.DelaySpeed.FAST, com.example.data.model.DelaySpeed.fromStorage("INSTANT"))
        assertEquals(com.example.data.model.DelaySpeed.LATE_NIGHT, com.example.data.model.DelaySpeed.fromStorage("LATE_NIGHT"))

        val unmatched = engine.generateReply(
            userText = "quantum bicycles singing quietly",
            bank = bank,
            context = ContextSnapshot(effectiveTimeOfDay = TimeOfDay.EVENING),
            memory = MemorySlots(),
            recentHashes = emptyList()
        )
        assertTrue(unmatched.isUnmatched)

        val followUpContext = ContextSnapshot(
            recentMoods = listOf(Mood.ROMANTIC),
            lastBotCategory = Mood.ROMANTIC,
            lastBotText = "Glad you're here.",
            effectiveTimeOfDay = TimeOfDay.EVENING
        )
        val quoted = engine.generateReply("sach?", bank, followUpContext, MemorySlots(), emptyList())
        assertTrue(quoted.shouldAttachQuote)
        assertFalse(quoted.isUnmatched)
    }

    @Test
    fun v5DedicatedPacksExistAndMatchCouragePhilosophySliceOfLife() {
        val shards = bank.map { it.shardName }.toSet()
        assertTrue(DefaultLineBank.SHARD_VENTING_COMFORT_V5 in shards)
        assertTrue(DefaultLineBank.SHARD_COURAGE_V5 in shards)
        assertTrue(DefaultLineBank.SHARD_PHILOSOPHY_V5 in shards)
        assertTrue(DefaultLineBank.SHARD_SLICE_OF_LIFE_V5 in shards)

        val ctx = ContextSnapshot(effectiveTimeOfDay = TimeOfDay.EVENING)

        val courageReply = engine.generateReply("I feel stuck on my project, need himmat", bank, ctx, MemorySlots(), emptyList())
        assertEquals(Mood.COURAGE_MOTIVATION, courageReply.selectedCategory)
        assertEquals(DefaultLineBank.SHARD_COURAGE_V5, courageReply.sourceShard)

        val philosophyReply = engine.generateReply("Tell me something about Nietzsche or Ibn Sina", bank, ctx, MemorySlots(), emptyList())
        assertEquals(Mood.PHILOSOPHY_NOTES, philosophyReply.selectedCategory)
        assertEquals(DefaultLineBank.SHARD_PHILOSOPHY_V5, philosophyReply.sourceShard)

        val sliceReply = engine.generateReply("Evening bazaar with rain and chai", bank, ctx, MemorySlots(), emptyList())
        assertEquals(Mood.SLICE_OF_LIFE, sliceReply.selectedCategory)
        assertEquals(DefaultLineBank.SHARD_SLICE_OF_LIFE_V5, sliceReply.sourceShard)
    }

    @Test
    fun v5DomainFollowUpsAndExportBrandUseHoor() {
        val philContext = ContextSnapshot(
            recentMoods = listOf(Mood.PHILOSOPHY_NOTES),
            lastBotCategory = Mood.PHILOSOPHY_NOTES,
            lastBotText = "Socrates said the unexamined life isn't worth living.",
            effectiveTimeOfDay = TimeOfDay.LATE_NIGHT
        )
        val followUp = engine.generateReply("why?", bank, philContext, MemorySlots(), emptyList())
        assertTrue(followUp.isFollowUp)
        assertEquals(Mood.FOLLOW_UP, followUp.selectedCategory)

        val exported = ShardJsonCodec.exportToJson(bank.take(3), "v5_check")
        assertTrue(exported.contains("\"app\": \"Hoor\""))
        assertTrue(exported.contains("\"version\": 5"))
    }

    @Test
    fun v6ShardStudioAuditsNearDuplicatesSplitsAndMerges() {
        val sampleLines = listOf(
            com.example.data.model.ReplyLine(
                id = 1L,
                text = "Take a deep breath and rest tonight with warm chai",
                category = "comfort",
                language = "en",
                shardName = "shard_a",
                isBuiltin = false,
                normalizedHash = ShardJsonCodec.computeHash("Take a deep breath and rest tonight with warm chai", "comfort")
            ),
            com.example.data.model.ReplyLine(
                id = 2L,
                text = "Take a deep breath and rest tonight with warm chai",
                category = "comfort",
                language = "en",
                shardName = "shard_b",
                isBuiltin = false,
                normalizedHash = ShardJsonCodec.computeHash("Take a deep breath and rest tonight with warm chai", "comfort")
            ),
            com.example.data.model.ReplyLine(
                id = 3L,
                text = "Take a deep breath and rest tonight with warm chaai",
                category = "comfort",
                language = "en",
                shardName = "shard_b",
                isBuiltin = false,
                normalizedHash = ShardJsonCodec.computeHash("Take a deep breath and rest tonight with warm chaai", "comfort")
            ),
            com.example.data.model.ReplyLine(
                id = 4L,
                text = "   ",
                category = "comfort",
                language = "en",
                shardName = "shard_b",
                isBuiltin = false,
                normalizedHash = "blank_hash"
            ),
            com.example.data.model.ReplyLine(
                id = 5L,
                text = "Bazaar ki barish mein chai ka alag maza hota hai",
                category = "slice_of_life",
                language = "ur",
                shardName = "shard_b",
                isBuiltin = false,
                normalizedHash = ShardJsonCodec.computeHash("Bazaar ki barish mein chai ka alag maza hota hai", "slice_of_life")
            )
        )

        val audit = com.example.engine.ShardStudioEngine.auditBank(sampleLines)
        assertEquals(1, audit.exactDuplicates)
        assertEquals(1, audit.nearDuplicates.size)
        assertEquals(1, audit.brokenEntries.size)

        val byLang = com.example.engine.ShardStudioEngine.splitLines(sampleLines.filter { it.text.isNotBlank() }, com.example.data.model.ShardSplitMode.BY_LANGUAGE)
        assertTrue(byLang.containsKey("English"))
        assertTrue(byLang.containsKey("Roman Urdu"))

        val (merged, dropped) = com.example.engine.ShardStudioEngine.mergeAndClean(sampleLines, "merged_v6", removeNearDuplicates = true)
        assertEquals(2, merged.size)
        assertEquals(3, dropped)
        assertTrue(merged.all { it.shardName == "merged_v6" })
    }

    @Test
    fun v6RegressionSuitePassesAllPresetsWithZeroFallback() {
        val report = com.example.engine.RegressionTestRunner.runSuite(
            bank = bank,
            memory = MemorySlots(nickname = "TestUser", favoriteDrink = "chai"),
            seed = 2026
        )
        assertEquals(12, report.totalCases)
        assertEquals(0, report.fallbackCount)
        assertEquals(report.totalCases, report.passedCount)
        assertEquals(report.noRepeatChecksTotal, report.noRepeatChecksPassed)
    }

    @Test
    fun v6PrivacyBackupRoundTripAndRejectsIdentityOverride() {
        val settings = com.example.data.repository.PersistedChatSettings(
            timeOverride = TimeOfDay.LATE_NIGHT,
            delaySpeed = com.example.data.model.DelaySpeed.LATE_NIGHT,
            darkTheme = true,
            bondPoints = 72,
            showBondMeter = false,
            dailyStreak = 5,
            lastMood = Mood.PHILOSOPHY_NOTES,
            appearance = com.example.data.model.ChatAppearance(
                bubbleTheme = com.example.data.model.ChatBubbleTheme.DARK_GREEN_BLACK,
                wallpaperPreset = com.example.data.model.WallpaperPreset.FOREST_NOIR,
                wallpaperDim = 0.45f,
                wallpaperBlurDp = 6f,
                avatarPreset = com.example.data.model.AvatarPreset.CRESCENT_EMBER
            )
        )
        val memory = MemorySlots(
            name = "Amina",
            nickname = "Ami",
            favoriteDrink = "kahwa",
            currentVibe = "reflective",
            age = "24",
            qualification = "BS CS",
            work = "Designer",
            city = "Lahore",
            likes = "biryani, lo-fi"
        )
        val unmatched = listOf(
            com.example.data.model.UnmatchedPhrase(
                id = 10L,
                phrase = "chai thandi hogayi",
                normalized = "chai thandi hogayi",
                hitCount = 2,
                lastSeenMs = 123456L,
                timeOfDay = "evening"
            )
        )

        val exported = com.example.data.bank.PrivacyBackupCodec.exportToJson(settings, memory, unmatched)
        assertTrue(exported.contains("\"app\": \"Hoor\""))
        assertTrue(exported.contains("\"version\": 8"))
        assertTrue(exported.contains("\"type\": \"hoor_privacy_backup\""))

        // Inject forbidden locked identity override fields to verify they are rejected
        val tampered = exported.replaceFirst("{", "{\"appName\": \"FakeBot\", \"launcherIcon\": \"evil.png\",")
        val parsed = com.example.data.bank.PrivacyBackupCodec.parse(
            tampered,
            com.example.data.repository.PersistedChatSettings()
        )
        assertTrue(parsed.warnings.any { it.contains("locked identity", ignoreCase = true) })
        assertEquals(TimeOfDay.LATE_NIGHT, parsed.settingsPatch?.timeOverride)
        assertEquals(72, parsed.settingsPatch?.bondPoints)
        assertEquals(com.example.data.model.ChatBubbleTheme.DARK_GREEN_BLACK, parsed.settingsPatch?.appearance?.bubbleTheme)
        assertEquals("Ami", parsed.memorySlots?.nickname)
        assertEquals("24", parsed.memorySlots?.age)
        assertEquals("BS CS", parsed.memorySlots?.qualification)
        assertEquals("Designer", parsed.memorySlots?.work)
        assertEquals("Lahore", parsed.memorySlots?.city)
        assertEquals("biryani, lo-fi", parsed.memorySlots?.likes)
        assertEquals(1, parsed.unmatchedPhrases.size)
        assertEquals("chai thandi hogayi", parsed.unmatchedPhrases[0].phrase)

        // Verify backward compatibility with a v6 backup missing the 5 new profile fields
        val legacyV6 = """
            {
              "version": 6,
              "app": "Hoor",
              "type": "hoor_privacy_backup",
              "memory": {"name": "Bilal", "nickname": "Bil", "favoriteDrink": "chai", "currentVibe": "calm"}
            }
        """.trimIndent()
        val legacyParsed = com.example.data.bank.PrivacyBackupCodec.parse(
            legacyV6,
            com.example.data.repository.PersistedChatSettings()
        )
        assertEquals("Bil", legacyParsed.memorySlots?.nickname)
        assertEquals("", legacyParsed.memorySlots?.city)
        assertEquals("", legacyParsed.memorySlots?.age)
    }

    @Test
    fun v7SixScenarioAuditPassesAllMultiTurnFlowsWithZeroFallback() {
        val report = com.example.engine.ChatAuditRunner.runAuditSuite(
            bank = bank,
            memory = MemorySlots(nickname = "AuditUser", favoriteDrink = "chai"),
            seed = 707
        )
        assertEquals(6, report.scenarioCount)
        assertEquals(0, report.fallbackCount)
        assertEquals(report.noRepeatTotal, report.noRepeatPassed)

        // Show exact failure details if any scenario turn ever drifts
        val failedSteps = report.scenarios.flatMap { sc ->
            sc.steps.filter { !it.passed }.map { step ->
                "${sc.spec.id} T${step.stepIndex} '${step.userPrompt}' -> mood=${step.matchedMood}, cat=${step.selectedCategory}, expected=${sc.spec.steps[step.stepIndex - 1].expectedMoods}, fallback=${step.isFallback}, noRep=${step.noRepeatPassed}"
            }
        }
        assertTrue("Expected all 6 scenarios to pass, but got failures: $failedSteps", failedSteps.isEmpty())
        assertEquals(6, report.passedScenarios)
    }

    @Test
    fun v7ToneGuardrailsBlockPlayfulEmojisAndJokesAndKeepNotesConcise() {
        // After sadness, playful emojis and jokes must be stripped
        val sanitized = com.example.engine.ToneGuardrails.sanitizeReply(
            text = "Haha just kidding 😂🔥 Take a slow breath tonight. 🌙",
            category = Mood.COMFORT,
            userMood = Mood.SAD,
            recentMoods = listOf(Mood.SAD, Mood.ANGRY)
        )
        assertTrue(sanitized.applied)
        assertFalse(sanitized.text.contains("😂"))
        assertFalse(sanitized.text.contains("🔥"))
        assertFalse(sanitized.text.contains("just kidding", ignoreCase = true))

        // Long philosophy reply must stay concise (max 2 sentences / <= 215 chars)
        val longPhil = "Nietzsche argued that adversity sharpens character and teaches endurance. " +
            "Ibn Sina noted that calm reflection anchors the soul through storms. " +
            "Socrates insisted that asking honest questions dissolves illusions across every generation. " +
            "Marcus Aurelius added that our judgment shapes our peace more than events themselves."
        val concise = com.example.engine.ToneGuardrails.sanitizeReply(
            text = longPhil,
            category = Mood.PHILOSOPHY_NOTES,
            userMood = Mood.PHILOSOPHY_NOTES,
            recentMoods = emptyList()
        )
        assertTrue(concise.applied)
        assertTrue(concise.text.length <= 215)
        assertFalse(concise.text.contains("Marcus Aurelius"))

        // Candidate filter drops teasing/hyper lines during anger
        val pool = listOf(
            com.example.data.model.ReplyLine(id = 1, text = "Caught in 4K drama 😂", category = "jealousy_teasing", tone = "teasing", normalizedHash = "h1"),
            com.example.data.model.ReplyLine(id = 2, text = "I'm listening calmly, take a breath.", category = "comfort", tone = "calm", normalizedHash = "h2")
        )
        val (safePool, filtered) = com.example.engine.ToneGuardrails.filterCandidateLines(pool, sensitiveContext = true)
        assertTrue(filtered)
        assertEquals(1, safePool.size)
        assertEquals("h2", safePool[0].normalizedHash)
    }

    @Test
    fun v7TranscriptAuditAnalyzerReportsMoodsFallbacksAndFeedback() {
        val msgs = listOf(
            com.example.data.model.ChatMessage(id = 1, text = "hi", sender = com.example.data.model.MessageSender.USER),
            com.example.data.model.ChatMessage(id = 2, text = "Salam!", sender = com.example.data.model.MessageSender.BOT, moodTag = "Greeting", feedbackStatus = com.example.data.model.BubbleFeedback.GOOD),
            com.example.data.model.ChatMessage(id = 3, text = "feeling low", sender = com.example.data.model.MessageSender.USER),
            com.example.data.model.ChatMessage(id = 4, text = "I hear you.", sender = com.example.data.model.MessageSender.BOT, moodTag = "Comfort", feedbackStatus = com.example.data.model.BubbleFeedback.GOOD),
            com.example.data.model.ChatMessage(id = 5, text = "xyz", sender = com.example.data.model.MessageSender.USER),
            com.example.data.model.ChatMessage(id = 6, text = "Tell me more?", sender = com.example.data.model.MessageSender.BOT, moodTag = "Fallback", feedbackStatus = com.example.data.model.BubbleFeedback.OFF_TONE),
            com.example.data.model.ChatMessage(id = 7, text = "System note", sender = com.example.data.model.MessageSender.SYSTEM)
        )

        val summary = com.example.engine.TranscriptAuditAnalyzer.analyze(msgs, windowSize = 20, queuedReviewCount = 1)
        assertEquals(20, summary.windowRequested)
        assertEquals(6, summary.totalAudited) // system excluded
        assertEquals(3, summary.userMessages)
        assertEquals(3, summary.botMessages)
        assertEquals(1, summary.fallbackCount)
        assertEquals(33, summary.fallbackRatePct)
        assertEquals(2, summary.goodCount)
        assertEquals(1, summary.offToneCount)
        assertEquals(1, summary.queuedReviewCount)
        assertEquals(3, summary.moodDistribution.size)
        assertEquals(1, summary.recentOffTonePreviews.size)
    }

    @Test
    fun v7PersonaQaReturnsLockedAnswersAndReciprocalProfileFollowUps() {
        val memory = MemorySlots(
            nickname = "Hamza",
            age = "25",
            qualification = "BS CS",
            work = "Android dev",
            city = "Lahore",
            likes = "biryani and lo-fi"
        )
        val ctx = ContextSnapshot(effectiveTimeOfDay = TimeOfDay.EVENING)

        val doReply = engine.generateReply("tum kya karti ho?", bank, ctx, memory, emptyList())
        assertTrue(doReply.isPersonaQa)
        assertTrue(doReply.text.contains("Hoor"))
        assertTrue(doReply.text.contains("Android dev"))

        val cityReply = engine.generateReply("kahan rehti ho?", bank, ctx, memory, emptyList())
        assertTrue(cityReply.isPersonaQa)
        assertTrue(cityReply.text.contains("Lahore"))
        assertTrue(cityReply.text.contains("device", ignoreCase = true))

        val ageReply = engine.generateReply("age?", bank, ctx, memory, emptyList())
        assertTrue(ageReply.isPersonaQa)
        assertTrue(ageReply.text.contains("25"))

        val qualReply = engine.generateReply("qualification?", bank, ctx, memory, emptyList())
        assertTrue(qualReply.isPersonaQa)
        assertTrue(qualReply.text.contains("BS CS"))

        val likesReply = engine.generateReply("tumhein kya pasand hai?", bank, ctx, memory, emptyList())
        assertTrue(likesReply.isPersonaQa)
        assertTrue(likesReply.text.contains("biryani and lo-fi"))

        val whoReply = engine.generateReply("who are you?", bank, ctx, memory, emptyList())
        assertTrue(whoReply.isPersonaQa)
        assertTrue(whoReply.text.contains("Hoor"))
        assertTrue(whoReply.text.contains("Hamza"))
    }

    @Test
    fun v7GuidedIcebreakerAdvancesSkipsAndExtractsCorrections() {
        val ctx = ContextSnapshot(effectiveTimeOfDay = TimeOfDay.EVENING)
        val step1 = engine.generateReply(
            userText = "Hamza",
            bank = bank,
            context = ctx,
            memory = MemorySlots(),
            recentHashes = emptyList(),
            pendingIcebreaker = com.example.data.model.IcebreakerField.NAME,
            icebreakerAllowed = true
        )
        assertEquals("Hamza", step1.updatedMemory?.nickname)
        assertEquals(com.example.data.model.IcebreakerField.AGE, step1.nextPendingIcebreaker)

        val step2 = engine.generateReply(
            userText = "24",
            bank = bank,
            context = ctx,
            memory = step1.updatedMemory ?: MemorySlots(),
            recentHashes = emptyList(),
            pendingIcebreaker = step1.nextPendingIcebreaker,
            icebreakerAllowed = true
        )
        assertEquals("24", step2.updatedMemory?.age)
        assertEquals(com.example.data.model.IcebreakerField.QUALIFICATION, step2.nextPendingIcebreaker)

        // Mid-chat natural correction (Roman Urdu + English)
        val correction = engine.generateReply(
            userText = "actually my city is Lahore",
            bank = bank,
            context = ctx,
            memory = step2.updatedMemory ?: MemorySlots(),
            recentHashes = emptyList(),
            pendingIcebreaker = step2.nextPendingIcebreaker,
            icebreakerAllowed = true
        )
        assertEquals("Lahore", correction.updatedMemory?.city)

        val workCorrection = engine.generateReply(
            userText = "mera kaam designer hai",
            bank = bank,
            context = ctx,
            memory = correction.updatedMemory ?: MemorySlots(),
            recentHashes = emptyList(),
            pendingIcebreaker = correction.nextPendingIcebreaker,
            icebreakerAllowed = true
        )
        assertEquals("designer", workCorrection.updatedMemory?.work)

        // Skip phrase exits cleanly without blocking chat
        val skipped = engine.generateReply(
            userText = "baad mein",
            bank = bank,
            context = ctx,
            memory = workCorrection.updatedMemory ?: MemorySlots(),
            recentHashes = emptyList(),
            pendingIcebreaker = com.example.data.model.IcebreakerField.LIKES,
            icebreakerAllowed = true
        )
        assertTrue(skipped.icebreakerSkipped)
        assertNull(skipped.nextPendingIcebreaker)

        // Low-mood messages are never swallowed as icebreaker answers
        val sadTurn = engine.generateReply(
            userText = "I feel really sad and tired",
            bank = bank,
            context = ctx,
            memory = MemorySlots(),
            recentHashes = emptyList(),
            pendingIcebreaker = com.example.data.model.IcebreakerField.QUALIFICATION,
            icebreakerAllowed = true
        )
        assertNull(sadTurn.updatedMemory)
        assertEquals(Mood.SAD, sadTurn.detectedUserMood)
    }

    @Test
    fun v72CoachJsonShardLoadsAllFiveLevels() {
        val jsonText = java.io.File("src/main/assets/coach_lessons_v1.json").readText(Charsets.UTF_8)
        val lessons = com.example.data.bank.CoachLessonBank.parseJson(jsonText)
        assertEquals(25, lessons.size)
        com.example.data.model.CoachLevel.entries.forEach { level ->
            assertEquals(5, lessons.count { it.level == level })
        }
    }

    @Test
    fun v72CoachSoftCorrectionLoopRetrySkipAndAutoPause() {
        val lessons = com.example.data.bank.CoachLessonBank.fallbackLessons()
        val ctx = ContextSnapshot(effectiveTimeOfDay = TimeOfDay.EVENING)

        // 1. Roman Urdu bridge triggers soft correction (alternative + reason + retry prompt) and positive bond
        val urCorrection = engine.generateReply(
            userText = "chalo chai peete hain",
            bank = bank,
            context = ctx,
            memory = MemorySlots(),
            recentHashes = emptyList(),
            coachModeEnabled = true,
            coachLevel = com.example.data.model.CoachLevel.ROMAN_URDU_BRIDGES,
            coachLessonIndex = 0,
            coachLessons = lessons
        )
        assertTrue(urCorrection.isCoachReply)
        assertTrue(urCorrection.text.contains("Let's grab some chai."))
        assertTrue(urCorrection.text.contains("Why:"))
        assertTrue(urCorrection.bondPointsEarned >= 1)
        assertEquals("Let's grab some chai.", urCorrection.nextCoachRetryTarget)

        // 2. Clean retry attempt praises warmly, clears retry target, and advances lesson
        val retryReply = engine.generateReply(
            userText = "Let's grab some chai",
            bank = bank,
            context = ctx,
            memory = MemorySlots(),
            recentHashes = emptyList(),
            coachModeEnabled = true,
            coachLevel = com.example.data.model.CoachLevel.ROMAN_URDU_BRIDGES,
            coachLessonIndex = 0,
            coachRetryTarget = urCorrection.nextCoachRetryTarget.orEmpty(),
            coachLessons = lessons
        )
        assertTrue(retryReply.isCoachReply)
        assertTrue(retryReply.coachCompletedAttempt)
        assertEquals("", retryReply.nextCoachRetryTarget)
        assertTrue(retryReply.bondPointsEarned >= 2)

        // 3. Broken English gets soft correction + zero bond penalty
        val enCorrection = engine.generateReply(
            userText = "I didn't went there",
            bank = bank,
            context = ctx,
            memory = MemorySlots(),
            recentHashes = emptyList(),
            coachModeEnabled = true,
            coachLevel = com.example.data.model.CoachLevel.DAILY_MICRO,
            coachLessonIndex = 0,
            coachLessons = lessons
        )
        assertTrue(enCorrection.isCoachReply)
        assertTrue(enCorrection.text.contains("I didn't go there today."))
        assertTrue(enCorrection.bondPointsEarned >= 1)

        // 4. Skip / normal chat exits Coach Mode cleanly anytime
        val exitReply = engine.generateReply(
            userText = "normal chat",
            bank = bank,
            context = ctx,
            memory = MemorySlots(),
            recentHashes = emptyList(),
            coachModeEnabled = true,
            coachLevel = com.example.data.model.CoachLevel.DAILY_MICRO,
            coachLessonIndex = 0,
            coachLessons = lessons
        )
        assertTrue(exitReply.coachExited)
        assertFalse(exitReply.coachPausedForMood)

        // 5. Venting / sadness / anger auto-pauses Coach Mode and switches to warm listening
        val sadPause = engine.generateReply(
            userText = "I feel so angry and sad today",
            bank = bank,
            context = ctx,
            memory = MemorySlots(),
            recentHashes = emptyList(),
            coachModeEnabled = true,
            coachLevel = com.example.data.model.CoachLevel.GREETINGS_SURVIVAL,
            coachLessonIndex = 0,
            coachLessons = lessons
        )
        assertTrue(sadPause.coachPausedForMood)
        assertFalse(sadPause.isCoachReply)
    }

    @Test
    fun v8UniversalCleanerHandlesStretchedLettersRepeatsPunctuationAndUrduScript() {
        val cleaned = com.example.engine.IntentUnderstandingPipeline.cleanInput(
            "main main   goood!!!   nhiii...  yaar  😔"
        )
        assertTrue(cleaned.cleaned.contains("good"))
        assertFalse(cleaned.cleaned.contains("main main"))
        assertTrue(cleaned.cleaned.contains("nahi"))
        assertTrue(cleaned.isNegated)
        assertTrue(cleaned.emojis.contains("😔"))
        assertTrue(cleaned.removedFillers.contains("yaar"))

        val urduCleaned = com.example.engine.IntentUnderstandingPipeline.cleanInput("میں بہت اداس ہوں")
        assertTrue(urduCleaned.transliteratedUrdu)
        assertTrue(urduCleaned.cleaned.contains("udaas"))

        val p = com.example.engine.IntentUnderstandingPipeline
        assertEquals(p.phoneticKey("biryani"), p.phoneticKey("byryani"))
        assertEquals(p.phoneticKey("qorma"), p.phoneticKey("korma"))
        assertEquals(p.phoneticKey("khush"), p.phoneticKey("kush"))
        assertEquals(p.phoneticKey("zindagi"), p.phoneticKey("jindagi"))
        assertEquals(p.phoneticKey("theek"), p.phoneticKey("tik"))
    }

    @Test
    fun v8DynamicShardVocabularyMatchesCustomPhoneticKeywordsWithoutHardcoding() {
        val customLine = com.example.data.model.ReplyLine(
            id = 9999L,
            text = "Steaming biryani and qorma nights hit different!",
            category = Mood.SLICE_OF_LIFE.key,
            keywords = "biryani, qorma, zaiqa",
            language = "mix",
            shardName = "custom_foodie_pack",
            isBuiltin = false,
            normalizedHash = ShardJsonCodec.computeHash(
                "Steaming biryani and qorma nights hit different!",
                Mood.SLICE_OF_LIFE.key
            )
        )
        val extendedBank = bank + customLine
        val ctx = ContextSnapshot(effectiveTimeOfDay = TimeOfDay.EVENING)

        val reply = engine.generateReply(
            userText = "yaar aj bas byryani aur korma thora",
            bank = extendedBank,
            context = ctx,
            memory = MemorySlots(),
            recentHashes = emptyList()
        )
        assertEquals(Mood.SLICE_OF_LIFE, reply.selectedCategory)
        assertEquals("custom_foodie_pack", reply.sourceShard)
        assertTrue((reply.debugTrace?.dynamicVocabSize ?: 0) > 50)
    }

    @Test
    fun v8OrderIndependentBagOfConceptsAndNegationPolarityWork() {
        val ctx = ContextSnapshot(effectiveTimeOfDay = TimeOfDay.EVENING)

        // Rearranged word order + heavy filler words across courage/project topic
        val scrambled = engine.generateReply(
            userText = "yaar abhi project bas thora stuck main hoon",
            bank = bank,
            context = ctx,
            memory = MemorySlots(),
            recentHashes = emptyList()
        )
        assertEquals(Mood.COURAGE_MOTIVATION, scrambled.selectedCategory)
        assertFalse(scrambled.isUnmatched)

        // Negated positive intents must NOT resolve to HAPPY
        val negatedUr = engine.generateReply(
            userText = "main khush nahi hoon aaj",
            bank = bank,
            context = ctx,
            memory = MemorySlots(),
            recentHashes = emptyList()
        )
        assertTrue(negatedUr.detectedUserMood != Mood.HAPPY)
        assertTrue(negatedUr.selectedCategory == Mood.SAD || negatedUr.selectedCategory == Mood.COMFORT)
        assertTrue(negatedUr.debugTrace?.negationDetected == true)

        val negatedEn = engine.generateReply(
            userText = "I am not happy right now",
            bank = bank,
            context = ctx,
            memory = MemorySlots(),
            recentHashes = emptyList()
        )
        assertTrue(negatedEn.detectedUserMood != Mood.HAPPY)
        assertTrue(negatedEn.selectedCategory == Mood.SAD || negatedEn.selectedCategory == Mood.COMFORT)

        // Negated rest ("can't sleep") must stay TIRED / COMFORT, never HAPPY
        val cantSleep = engine.generateReply(
            userText = "still awake, can't sleep tonight",
            bank = bank,
            context = ContextSnapshot(effectiveTimeOfDay = TimeOfDay.LATE_NIGHT),
            memory = MemorySlots(),
            recentHashes = emptyList()
        )
        assertTrue(cantSleep.selectedCategory == Mood.TIRED || cantSleep.selectedCategory == Mood.COMFORT)
    }

    @Test
    fun v8SmartClarificationAndUnmatchedVaultMetadataCapture() {
        val ctx = ContextSnapshot(effectiveTimeOfDay = TimeOfDay.EVENING)
        val unknown = engine.generateReply(
            userText = "quantum bicycles singing quietly",
            bank = bank,
            context = ctx,
            memory = MemorySlots(),
            recentHashes = emptyList()
        )
        assertTrue(unknown.isUnmatched)
        assertTrue(unknown.debugTrace?.clarificationTriggered == true)
        assertTrue(unknown.text.contains("?"))
        assertTrue(unknown.unmatchedCleaned.isNotBlank())
        assertTrue(unknown.unmatchedPhonetic.isNotBlank())

        val vaultJson = ShardJsonCodec.exportUnmatchedVaultToJson(
            listOf(
                com.example.data.model.UnmatchedPhrase(
                    id = 10L,
                    phrase = "quantum bicycles singing quietly",
                    normalized = "quantum bicycles singing quietly",
                    hitCount = 2,
                    timeOfDay = "evening",
                    cleaned = unknown.unmatchedCleaned,
                    phonetic = unknown.unmatchedPhonetic,
                    topCandidates = unknown.unmatchedTopCandidates.ifBlank { "none" }
                )
            )
        )
        assertTrue(vaultJson.contains("\"raw\""))
        assertTrue(vaultJson.contains("\"cleaned\""))
        assertTrue(vaultJson.contains("\"phonetic\""))
        assertTrue(vaultJson.contains("\"topCandidates\""))
    }

    @Test
    fun v9TermsAcceptedRoundTripsInPrivacyBackup() {
        val acceptedSettings = com.example.data.repository.PersistedChatSettings(termsAccepted = true)
        val exported = com.example.data.bank.PrivacyBackupCodec.exportToJson(
            acceptedSettings,
            MemorySlots(),
            emptyList()
        )
        assertTrue(exported.contains("\"termsAccepted\": true"))

        val restored = com.example.data.bank.PrivacyBackupCodec.parse(
            exported,
            com.example.data.repository.PersistedChatSettings(termsAccepted = false)
        )
        assertEquals(true, restored.settingsPatch?.termsAccepted)

        // Older backups lacking termsAccepted keep current setting untouched
        val legacyJson = """{"version": 7, "app": "Hoor", "preferences": {"darkTheme": true}}"""
        val fromLegacy = com.example.data.bank.PrivacyBackupCodec.parse(
            legacyJson,
            com.example.data.repository.PersistedChatSettings(termsAccepted = false)
        )
        assertEquals(false, fromLegacy.settingsPatch?.termsAccepted)
    }
}
