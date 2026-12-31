package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.R
import com.example.data.bank.DefaultLineBank
import com.example.data.bank.PrivacyBackupCodec
import com.example.data.bank.ShardJsonCodec
import com.example.data.local.AppDatabase
import com.example.data.local.ChatStateEntity
import com.example.data.local.MemorySlotEntity
import com.example.data.local.MessageEntity
import com.example.data.local.ReplyHistoryEntity
import com.example.data.local.ReplyLineEntity
import com.example.data.local.UnmatchedPhraseEntity
import com.example.data.model.ActiveScenarioState
import com.example.data.model.AvatarPreset
import com.example.data.model.BackupRestoreSummary
import com.example.data.model.BubbleFeedback
import com.example.data.model.CategoryCount
import com.example.data.model.ChatAppearance
import com.example.data.model.ChatBubbleTheme
import com.example.data.model.ChatMessage
import com.example.data.model.CoachLevel
import com.example.data.model.ContextSnapshot
import com.example.data.model.DelaySpeed
import com.example.data.model.IcebreakerField
import com.example.data.model.ImportSummary
import com.example.data.model.LanguageCount
import com.example.data.model.MemorySlots
import com.example.data.model.MessageSender
import com.example.data.model.MessageStatus
import com.example.data.model.Mood
import com.example.data.model.ReplyLine
import com.example.data.model.ScenarioId
import com.example.data.model.ShardSplitMode
import com.example.data.model.ShardStudioAuditReport
import com.example.data.model.ShardSummary
import com.example.data.model.StorageHealthReport
import com.example.data.model.TimeOfDay
import com.example.data.model.UnmatchedPhrase
import com.example.data.model.WallpaperPreset
import com.example.engine.ShardStudioEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class PersistedChatSettings(
    val recentMoods: List<Mood> = emptyList(),
    val lastBotCategory: Mood = Mood.GREETING,
    val lastBotText: String = "",
    val lastUserText: String = "",
    val activeScenario: ActiveScenarioState? = null,
    val timeOverride: TimeOfDay = TimeOfDay.AUTO,
    val delaySpeed: DelaySpeed = DelaySpeed.NATURAL,
    val darkTheme: Boolean = true,
    // v3
    val bondPoints: Int = 0,
    val showBondMeter: Boolean = true,
    val lastChatEpochMs: Long = 0L,
    val lastChatDayKey: String = "",
    val dailyStreak: Int = 0,
    val lastMood: Mood = Mood.NEUTRAL,
    val duplicatesSkippedTotal: Int = 0,
    // v4
    val draftText: String = "",
    // v5 in-chat appearance customization
    val appearance: ChatAppearance = ChatAppearance(),
    // v7 Guided First-Contact icebreaker state
    val pendingIcebreaker: IcebreakerField? = null,
    val icebreakerDismissed: Boolean = false,
    // v7.2 Love + Gentle Spoken English Coach (off by default)
    val coachModeEnabled: Boolean = false,
    val coachLevel: CoachLevel = CoachLevel.GREETINGS_SURVIVAL,
    val coachLessonIndex: Int = 0,
    val coachRetryTarget: String = "",
    // v9 Welcome / Terms & Privacy acceptance gate
    val termsAccepted: Boolean = false
)

data class ReturnCheckInSnapshot(
    val elapsedMillis: Long,
    val lastMood: Mood,
    val dailyStreak: Int
)

class ChatRepository(private val context: Context) {

    private val db = AppDatabase.getInstance(context)
    private val messageDao = db.messageDao()
    private val replyLineDao = db.replyLineDao()
    private val historyDao = db.replyHistoryDao()
    private val memoryDao = db.memoryDao()
    private val stateDao = db.chatStateDao()
    private val unmatchedDao = db.unmatchedPhraseDao()

    private val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val v2Categories = setOf(
        Mood.COMFORT.key,
        Mood.JEALOUSY_TEASING.key,
        Mood.RANDOM_CHECKIN.key,
        Mood.GOODBYE.key,
        Mood.CELEBRATION.key,
        Mood.FOLLOW_UP.key,
        Mood.COURAGE_MOTIVATION.key,
        Mood.PHILOSOPHY_NOTES.key,
        Mood.SLICE_OF_LIFE.key
    )

    val messagesFlow: Flow<List<ChatMessage>> = messageDao.observeAll().map { entities ->
        entities.map { entity ->
            ChatMessage(
                id = entity.id,
                text = entity.text,
                sender = runCatching { MessageSender.valueOf(entity.sender) }.getOrDefault(MessageSender.BOT),
                timestamp = entity.timestamp,
                status = runCatching { MessageStatus.valueOf(entity.status) }.getOrDefault(MessageStatus.READ),
                moodTag = entity.moodTag,
                scenarioTag = entity.scenarioTag,
                sourceShard = entity.sourceShard,
                reactionEmoji = entity.reactionEmoji,
                quotedMessageId = entity.quotedMessageId,
                quotedText = entity.quotedText,
                quotedSender = entity.quotedSender,
                feedbackStatus = BubbleFeedback.fromStorage(entity.feedbackStatus)
            )
        }
    }

    val memoryFlow: Flow<MemorySlots> = memoryDao.observe().map { entity ->
        if (entity == null) MemorySlots()
        else MemorySlots(
            name = entity.name,
            nickname = entity.nickname,
            favoriteDrink = entity.favoriteDrink,
            currentVibe = entity.currentVibe,
            age = entity.age,
            qualification = entity.qualification,
            work = entity.work,
            city = entity.city,
            likes = entity.likes
        )
    }

    val settingsFlow: Flow<PersistedChatSettings> = stateDao.observe().map { entity ->
        entity?.toSettings() ?: PersistedChatSettings()
    }

    val totalLinesFlow: Flow<Int> = replyLineDao.observeTotalCount()

    val historyCountFlow: Flow<Int> = historyDao.observeCount()

    val shardsFlow: Flow<List<ShardSummary>> = replyLineDao.observeShardSummaries().map { rows ->
        rows.map { ShardSummary(it.shardName, it.count, it.isBuiltin) }
    }

    val categoryCountsFlow: Flow<List<CategoryCount>> = replyLineDao.observeCategoryCounts().map { rows ->
        rows.map { row ->
            val mood = Mood.fromKey(row.category)
            CategoryCount(
                category = row.category,
                label = mood.label,
                count = row.count,
                isV2New = row.category in v2Categories
            )
        }
    }

    val languageCountsFlow: Flow<List<LanguageCount>> = replyLineDao.observeLanguageCounts().map { rows ->
        rows.map { row ->
            val label = when (row.language.lowercase()) {
                "en" -> "English"
                "ur" -> "Roman Urdu"
                "mix" -> "Bilingual / Mix"
                else -> row.language.uppercase()
            }
            LanguageCount(row.language, label, row.count)
        }
    }

    val unmatchedFlow: Flow<List<UnmatchedPhrase>> = unmatchedDao.observeAll().map { rows ->
        rows.map {
            UnmatchedPhrase(
                id = it.id,
                phrase = it.phrase,
                normalized = it.normalized,
                hitCount = it.hitCount,
                lastSeenMs = it.lastSeenMs,
                timeOfDay = it.timeOfDay,
                cleaned = it.cleaned,
                phonetic = it.phonetic,
                topCandidates = it.topCandidates
            )
        }
    }

    suspend fun ensureSeeded(): ReturnCheckInSnapshot? = withContext(Dispatchers.IO) {
        val builtins = DefaultLineBank.buildAll().map { it.toEntity() }
        replyLineDao.insertIgnoreBatch(builtins)

        val existingState = stateDao.get()
        val nowMs = System.currentTimeMillis()
        val todayKey = currentDayKey(nowMs)

        if (memoryDao.get() == null) {
            memoryDao.upsert(MemorySlotEntity())
        }

        if (existingState == null) {
            val tod = effectiveTimeOfDay(TimeOfDay.AUTO)
            val welcome = when (tod) {
                TimeOfDay.MORNING -> "Morning! Main Hoor hoon — 100% offline, yahin tumhare device par. Grab some chai and tell me how today's starting. ☀️"
                TimeOfDay.AFTERNOON -> "Hey! Main Hoor hoon — 100% offline companion chat (v5). Comfort, courage, philosophy & slice-of-life packs ready hain. Kya chal raha hai?"
                TimeOfDay.EVENING -> "Evening! Main Hoor hoon — fully offline, yahin hoon jab bhi dil kare baat karne ka. Din kaisa raha?"
                TimeOfDay.LATE_NIGHT -> "Still up? Main Hoor hoon — 100% offline, quiet night mode ready. Neend nahi aa rahi ya bas thori baat karni hai? 🌙"
                TimeOfDay.AUTO -> "Hey! Main Hoor hoon — 100% offline companion chat."
            }
            messageDao.insert(
                MessageEntity(
                    text = welcome,
                    sender = MessageSender.BOT.name,
                    timestamp = nowMs,
                    status = MessageStatus.READ.name,
                    moodTag = Mood.GREETING.label,
                    sourceShard = ReplyLine.BUILTIN_SHARD
                )
            )
            saveSettings(
                PersistedChatSettings(
                    lastBotCategory = Mood.GREETING,
                    lastBotText = welcome,
                    lastChatEpochMs = nowMs,
                    lastChatDayKey = todayKey,
                    dailyStreak = 1,
                    pendingIcebreaker = IcebreakerField.NAME,
                    icebreakerDismissed = false
                )
            )
            return@withContext null
        }

        val settings = existingState.toSettings()
        val updatedStreak = computeUpdatedStreak(settings.lastChatDayKey, todayKey, settings.dailyStreak)
        val elapsedMs = if (settings.lastChatEpochMs > 0L) (nowMs - settings.lastChatEpochMs).coerceAtLeast(0L) else 0L
        val crossedDay = settings.lastChatDayKey.isNotBlank() && settings.lastChatDayKey != todayKey
        val shouldCheckIn = elapsedMs >= 45 * 60 * 1000L || crossedDay

        saveSettings(
            settings.copy(
                lastChatEpochMs = nowMs,
                lastChatDayKey = todayKey,
                dailyStreak = updatedStreak
            )
        )

        if (shouldCheckIn) {
            ReturnCheckInSnapshot(
                elapsedMillis = elapsedMs,
                lastMood = settings.lastMood,
                dailyStreak = updatedStreak
            )
        } else {
            null
        }
    }

    private fun computeUpdatedStreak(lastDayKey: String, todayKey: String, currentStreak: Int): Int {
        if (lastDayKey.isBlank()) return 1
        if (lastDayKey == todayKey) return currentStreak.coerceAtLeast(1)
        val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterdayKey = dayFormat.format(yesterdayCal.time)
        return if (lastDayKey == yesterdayKey) currentStreak.coerceAtLeast(1) + 1 else 1
    }

    private fun currentDayKey(epochMs: Long): String = dayFormat.format(Date(epochMs))

    suspend fun getAllLines(): List<ReplyLine> = withContext(Dispatchers.IO) {
        replyLineDao.getAll().map { it.toDomain() }
    }

    suspend fun getRecentHistoryHashes(limit: Int = 150): List<String> = withContext(Dispatchers.IO) {
        historyDao.getRecentHashes(limit)
    }

    suspend fun recordUsedReplyHash(hash: String, category: String, keepCount: Int = 150) = withContext(Dispatchers.IO) {
        historyDao.insert(
            ReplyHistoryEntity(
                lineHash = hash,
                category = category,
                timestamp = System.currentTimeMillis()
            )
        )
        historyDao.trimTo(keepCount)
    }

    suspend fun resetReplyHistory() = withContext(Dispatchers.IO) {
        historyDao.clearAll()
    }

    suspend fun insertMessage(message: ChatMessage): Long = withContext(Dispatchers.IO) {
        messageDao.insert(
            MessageEntity(
                text = message.text,
                sender = message.sender.name,
                timestamp = message.timestamp,
                status = message.status.name,
                moodTag = message.moodTag,
                scenarioTag = message.scenarioTag,
                sourceShard = message.sourceShard,
                reactionEmoji = message.reactionEmoji,
                quotedMessageId = message.quotedMessageId,
                quotedText = message.quotedText,
                quotedSender = message.quotedSender,
                feedbackStatus = message.feedbackStatus?.storageKey
            )
        )
    }

    suspend fun markMessageDelivered(id: Long) = withContext(Dispatchers.IO) {
        messageDao.updateStatus(id, MessageStatus.DELIVERED.name)
    }

    suspend fun markMessageRead(id: Long) = withContext(Dispatchers.IO) {
        messageDao.updateStatus(id, MessageStatus.READ.name)
    }

    suspend fun attachReaction(id: Long, emoji: String?) = withContext(Dispatchers.IO) {
        messageDao.updateReaction(id, emoji)
    }

    suspend fun setMessageFeedback(
        messageId: Long,
        feedback: BubbleFeedback?,
        botText: String,
        precedingUserText: String?,
        timeOfDay: TimeOfDay
    ) = withContext(Dispatchers.IO) {
        messageDao.updateFeedback(messageId, feedback?.storageKey)
        if (feedback == BubbleFeedback.OFF_TONE) {
            val ctxPrefix = precedingUserText?.trim()?.take(48)?.takeIf { it.isNotEmpty() }
            val reviewPhrase = if (ctxPrefix != null) {
                "[OFF-TONE] \"$ctxPrefix\" → ${botText.trim().take(90)}"
            } else {
                "[OFF-TONE] ${botText.trim().take(120)}"
            }
            val normKey = "offtone_${botText.trim().lowercase().take(90)}"
            recordUnmatchedPhrase(reviewPhrase, normKey, timeOfDay)
        }
    }

    suspend fun recordUnmatchedPhrase(
        rawPhrase: String,
        normalized: String,
        timeOfDay: TimeOfDay,
        cleaned: String = "",
        phonetic: String = "",
        topCandidates: String = ""
    ) = withContext(Dispatchers.IO) {
        val cleanRaw = rawPhrase.trim().take(160)
        val cleanNorm = normalized.trim().take(160)
        if (cleanRaw.isEmpty() || cleanNorm.length < 2) return@withContext
        val safeCleaned = cleaned.trim().take(160).ifBlank { cleanNorm }
        val safePhonetic = phonetic.trim().take(160)
        val safeCandidates = topCandidates.trim().take(180)
        val existing = unmatchedDao.findByNormalized(cleanNorm)
        if (existing != null) {
            unmatchedDao.upsert(
                existing.copy(
                    hitCount = existing.hitCount + 1,
                    lastSeenMs = System.currentTimeMillis(),
                    timeOfDay = timeOfDay.key,
                    cleaned = safeCleaned.ifBlank { existing.cleaned },
                    phonetic = safePhonetic.ifBlank { existing.phonetic },
                    topCandidates = safeCandidates.ifBlank { existing.topCandidates }
                )
            )
        } else {
            unmatchedDao.upsert(
                UnmatchedPhraseEntity(
                    phrase = cleanRaw,
                    normalized = cleanNorm,
                    hitCount = 1,
                    lastSeenMs = System.currentTimeMillis(),
                    timeOfDay = timeOfDay.key,
                    cleaned = safeCleaned,
                    phonetic = safePhonetic,
                    topCandidates = safeCandidates
                )
            )
        }
    }

    suspend fun deleteUnmatchedPhrase(id: Long) = withContext(Dispatchers.IO) {
        unmatchedDao.deleteById(id)
    }

    suspend fun clearUnmatchedVault() = withContext(Dispatchers.IO) {
        unmatchedDao.clearAll()
    }

    suspend fun exportUnmatchedVaultToUri(uri: Uri): Int = withContext(Dispatchers.IO) {
        val rows = unmatchedDao.getAll().map {
            UnmatchedPhrase(
                id = it.id,
                phrase = it.phrase,
                normalized = it.normalized,
                hitCount = it.hitCount,
                lastSeenMs = it.lastSeenMs,
                timeOfDay = it.timeOfDay,
                cleaned = it.cleaned,
                phonetic = it.phonetic,
                topCandidates = it.topCandidates
            )
        }
        val json = ShardJsonCodec.exportUnmatchedVaultToJson(rows)
        context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
            writer.write(json)
        } ?: throw IllegalStateException("Could not write Unmatched Vault export.")
        rows.size
    }

    suspend fun saveDraft(draft: String) = withContext(Dispatchers.IO) {
        val current = getSettings()
        if (current.draftText != draft) {
            saveSettings(current.copy(draftText = draft))
        }
    }

    suspend fun clearConversation() = withContext(Dispatchers.IO) {
        messageDao.clearAll()
        val current = getSettings()
        saveSettings(
            current.copy(
                recentMoods = emptyList(),
                lastBotCategory = Mood.GREETING,
                lastBotText = "",
                lastUserText = "",
                activeScenario = null
            )
        )
        messageDao.insert(
            MessageEntity(
                text = "Fresh slate — chat cleared. Your memory slots, Bond level, streak, Unmatched Vault, and imported shards are untouched. 🧡",
                sender = MessageSender.SYSTEM.name,
                timestamp = System.currentTimeMillis(),
                status = MessageStatus.READ.name
            )
        )
    }

    suspend fun saveMemory(memory: MemorySlots) = withContext(Dispatchers.IO) {
        memoryDao.upsert(
            MemorySlotEntity(
                id = 1,
                name = memory.name.trim(),
                nickname = memory.nickname.trim(),
                favoriteDrink = memory.favoriteDrink.trim(),
                currentVibe = memory.currentVibe.trim(),
                age = memory.age.trim(),
                qualification = memory.qualification.trim(),
                work = memory.work.trim(),
                city = memory.city.trim(),
                likes = memory.likes.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun forgetAllMemory() = withContext(Dispatchers.IO) {
        memoryDao.clear()
        memoryDao.upsert(MemorySlotEntity(id = 1))
    }

    suspend fun getMemory(): MemorySlots = withContext(Dispatchers.IO) {
        val e = memoryDao.get() ?: return@withContext MemorySlots()
        MemorySlots(
            name = e.name,
            nickname = e.nickname,
            favoriteDrink = e.favoriteDrink,
            currentVibe = e.currentVibe,
            age = e.age,
            qualification = e.qualification,
            work = e.work,
            city = e.city,
            likes = e.likes
        )
    }

    suspend fun getSettings(): PersistedChatSettings = withContext(Dispatchers.IO) {
        stateDao.get()?.toSettings() ?: PersistedChatSettings()
    }

    suspend fun saveSettings(settings: PersistedChatSettings) = withContext(Dispatchers.IO) {
        stateDao.upsert(
            ChatStateEntity(
                id = 1,
                recentMoodsCsv = settings.recentMoods.joinToString(",") { it.key },
                lastBotCategory = settings.lastBotCategory.key,
                lastBotText = settings.lastBotText,
                lastUserText = settings.lastUserText,
                activeScenarioId = settings.activeScenario?.scenarioId?.name,
                activeScenarioTurn = settings.activeScenario?.turn ?: 0,
                activeScenarioBranch = settings.activeScenario?.lastBranchKey ?: "",
                timeOverrideKey = settings.timeOverride.key,
                delaySpeedName = settings.delaySpeed.name,
                darkTheme = settings.darkTheme,
                bondPoints = settings.bondPoints,
                showBondMeter = settings.showBondMeter,
                lastChatEpochMs = settings.lastChatEpochMs,
                lastChatDayKey = settings.lastChatDayKey,
                dailyStreak = settings.dailyStreak,
                lastMoodKey = settings.lastMood.key,
                duplicatesSkippedTotal = settings.duplicatesSkippedTotal,
                draftText = settings.draftText,
                chatThemeKey = settings.appearance.bubbleTheme.name,
                wallpaperPresetKey = settings.appearance.wallpaperPreset.name,
                customWallpaperPath = settings.appearance.customWallpaperPath,
                wallpaperDim = settings.appearance.wallpaperDim,
                wallpaperBlurDp = settings.appearance.wallpaperBlurDp,
                avatarPresetKey = settings.appearance.avatarPreset.name,
                customAvatarPath = settings.appearance.customAvatarPath,
                pendingIcebreakerKey = settings.pendingIcebreaker?.key ?: "",
                icebreakerDismissed = settings.icebreakerDismissed,
                coachModeEnabled = settings.coachModeEnabled,
                coachLevelKey = settings.coachLevel.name,
                coachLessonIndex = settings.coachLessonIndex,
                coachRetryTarget = settings.coachRetryTarget,
                termsAccepted = settings.termsAccepted
            )
        )
    }

    suspend fun saveAppearance(appearance: ChatAppearance) = withContext(Dispatchers.IO) {
        val current = getSettings()
        saveSettings(current.copy(appearance = appearance))
    }

    /**
     * Copies a zero-permission Photo Picker URI into internal app storage so it persists offline
     * across app restarts without holding broad storage permissions.
     */
    suspend fun copyUriToInternalImage(uri: Uri, prefix: String, previousPath: String): String =
        withContext(Dispatchers.IO) {
            val destFile = File(context.filesDir, "${prefix}_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: throw IllegalStateException("Could not read selected image.")

            if (previousPath.isNotBlank() && previousPath != destFile.absolutePath) {
                runCatching {
                    val old = File(previousPath)
                    if (old.exists() && old.parentFile?.absolutePath == context.filesDir.absolutePath) {
                        old.delete()
                    }
                }
            }
            destFile.absolutePath
        }

    suspend fun deleteInternalImage(path: String) = withContext(Dispatchers.IO) {
        if (path.isBlank()) return@withContext
        runCatching {
            val old = File(path)
            if (old.exists() && old.parentFile?.absolutePath == context.filesDir.absolutePath) {
                old.delete()
            }
        }
    }

    suspend fun buildContextSnapshot(settings: PersistedChatSettings): ContextSnapshot = withContext(Dispatchers.IO) {
        val historyCount = historyDao.getRecentHashes(150).size
        ContextSnapshot(
            recentMoods = settings.recentMoods,
            lastBotCategory = settings.lastBotCategory,
            lastBotText = settings.lastBotText,
            lastUserText = settings.lastUserText,
            activeScenario = settings.activeScenario,
            effectiveTimeOfDay = effectiveTimeOfDay(settings.timeOverride),
            timeOverride = settings.timeOverride,
            historyWindowCount = historyCount,
            maxHistoryWindow = 150
        )
    }

    fun effectiveTimeOfDay(override: TimeOfDay): TimeOfDay {
        return if (override != TimeOfDay.AUTO) override
        else TimeOfDay.fromHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
    }

    suspend fun importJsonFromUri(uri: Uri, displayName: String?): ImportSummary = withContext(Dispatchers.IO) {
        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            ?: throw IllegalStateException("Could not open selected JSON file.")
        importRawJson(raw, displayName ?: "imported_shard")
    }

    suspend fun importRawJson(rawJson: String, fallbackShardName: String): ImportSummary = withContext(Dispatchers.IO) {
        val payload = ShardJsonCodec.parse(rawJson, fallbackShardName)
        val existingHashes = replyLineDao.getAllHashes().toHashSet()

        val uniqueNew = mutableListOf<ReplyLineEntity>()
        var duplicateCount = 0

        for (line in payload.lines) {
            if (line.normalizedHash in existingHashes) {
                duplicateCount++
            } else {
                existingHashes.add(line.normalizedHash)
                uniqueNew.add(line.toEntity())
            }
        }

        var actuallyInserted = 0
        for (chunk in uniqueNew.chunked(500)) {
            val rowIds = replyLineDao.insertIgnoreBatch(chunk)
            actuallyInserted += rowIds.count { it != -1L }
            duplicateCount += rowIds.count { it == -1L }
        }

        val current = getSettings()
        saveSettings(current.copy(duplicatesSkippedTotal = current.duplicatesSkippedTotal + duplicateCount))

        val totalAfter = replyLineDao.countAll()
        ImportSummary(
            shardName = payload.shardName,
            added = actuallyInserted,
            duplicatesSkipped = duplicateCount,
            invalidSkipped = payload.invalidSkipped,
            totalInBankAfter = totalAfter,
            brokenSamples = payload.brokenSamples
        )
    }

    suspend fun exportJsonToUri(uri: Uri, importedOnly: Boolean): Int = withContext(Dispatchers.IO) {
        val entities = if (importedOnly) replyLineDao.getImportedOnly() else replyLineDao.getAll()
        val label = if (importedOnly) "imported_shards_backup" else "hoor_clean_bundle_v5"
        val json = ShardJsonCodec.exportToJson(entities.map { it.toDomain() }, label)
        context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
            writer.write(json)
        } ?: throw IllegalStateException("Could not write to selected location.")
        entities.size
    }

    suspend fun deleteImportedShard(shardName: String): Int = withContext(Dispatchers.IO) {
        replyLineDao.deleteImportedShard(shardName)
    }

    // ── v6 Shard Studio ──────────────────────────────────────────────────────

    suspend fun auditBank(): ShardStudioAuditReport = withContext(Dispatchers.IO) {
        val allLines = replyLineDao.getAll().map { it.toDomain() }
        ShardStudioEngine.auditBank(allLines)
    }

    suspend fun removeNearDuplicates(report: ShardStudioAuditReport): Int = withContext(Dispatchers.IO) {
        val ids = report.nearDuplicates.map { it.dropLineId }.filter { it > 0L }.distinct()
        if (ids.isEmpty()) return@withContext 0
        var removed = 0
        for (chunk in ids.chunked(250)) {
            removed += replyLineDao.deleteByIds(chunk)
        }
        val current = getSettings()
        saveSettings(current.copy(duplicatesSkippedTotal = current.duplicatesSkippedTotal + removed))
        removed
    }

    suspend fun exportSplitSliceToUri(
        uri: Uri,
        mode: ShardSplitMode,
        sliceKey: String
    ): Int = withContext(Dispatchers.IO) {
        val all = replyLineDao.getAll().map { it.toDomain() }
        val slice = ShardStudioEngine.splitLines(all, mode)[sliceKey].orEmpty()
        val label = ShardJsonCodec.sanitizeShardName("split_${mode.name.lowercase()}_$sliceKey")
        val json = ShardJsonCodec.exportToJson(slice, label)
        context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
            writer.write(json)
        } ?: throw IllegalStateException("Could not write split shard.")
        slice.size
    }

    suspend fun mergeShards(
        sourceShards: List<String>,
        targetShardName: String,
        removeNearDupes: Boolean = true
    ): ImportSummary = withContext(Dispatchers.IO) {
        val cleanTarget = ShardJsonCodec.sanitizeShardName(targetShardName)
        val allEntities = replyLineDao.getAll()
        val matching = allEntities.filter { !it.isBuiltin && it.shardName in sourceShards }.map { it.toDomain() }
        if (matching.isEmpty()) {
            return@withContext ImportSummary(cleanTarget, 0, 0, 0, allEntities.size)
        }
        val (merged, dropped) = ShardStudioEngine.mergeAndClean(matching, cleanTarget, removeNearDupes)
        sourceShards.forEach { replyLineDao.deleteImportedShard(it) }
        var added = 0
        for (chunk in merged.chunked(500)) {
            val rowIds = replyLineDao.insertIgnoreBatch(chunk.map { it.toEntity() })
            added += rowIds.count { it != -1L }
        }
        val totalAfter = replyLineDao.countAll()
        val current = getSettings()
        saveSettings(current.copy(duplicatesSkippedTotal = current.duplicatesSkippedTotal + dropped))
        ImportSummary(
            shardName = cleanTarget,
            added = added,
            duplicatesSkipped = dropped,
            invalidSkipped = 0,
            totalInBankAfter = totalAfter
        )
    }

    // ── v6 Privacy-Safe Backup & Clean Wipe ──────────────────────────────────

    suspend fun exportPrivacyBackupToUri(uri: Uri): Int = withContext(Dispatchers.IO) {
        val settings = getSettings()
        val memory = getMemory()
        val unmatched = unmatchedDao.getAll().map {
            UnmatchedPhrase(
                id = it.id,
                phrase = it.phrase,
                normalized = it.normalized,
                hitCount = it.hitCount,
                lastSeenMs = it.lastSeenMs,
                timeOfDay = it.timeOfDay,
                cleaned = it.cleaned,
                phonetic = it.phonetic,
                topCandidates = it.topCandidates
            )
        }
        val json = PrivacyBackupCodec.exportToJson(settings, memory, unmatched)
        context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
            writer.write(json)
        } ?: throw IllegalStateException("Could not write privacy backup.")
        unmatched.size
    }

    suspend fun importPrivacyBackupFromUri(uri: Uri): BackupRestoreSummary = withContext(Dispatchers.IO) {
        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            ?: throw IllegalStateException("Could not open selected backup file.")
        val currentSettings = getSettings()
        val parsed = PrivacyBackupCodec.parse(raw, currentSettings)

        if (parsed.settingsPatch != null) {
            saveSettings(parsed.settingsPatch)
        }
        if (parsed.memorySlots != null) {
            saveMemory(parsed.memorySlots)
        }
        var importedUnmatched = 0
        if (parsed.unmatchedPhrases.isNotEmpty()) {
            for (phrase in parsed.unmatchedPhrases) {
                val existing = unmatchedDao.findByNormalized(phrase.normalized)
                unmatchedDao.upsert(
                    if (existing != null) {
                        existing.copy(
                            hitCount = maxOf(existing.hitCount, phrase.hitCount),
                            lastSeenMs = maxOf(existing.lastSeenMs, phrase.lastSeenMs),
                            cleaned = phrase.cleaned.ifBlank { existing.cleaned },
                            phonetic = phrase.phonetic.ifBlank { existing.phonetic },
                            topCandidates = phrase.topCandidates.ifBlank { existing.topCandidates }
                        )
                    } else {
                        UnmatchedPhraseEntity(
                            phrase = phrase.phrase,
                            normalized = phrase.normalized,
                            hitCount = phrase.hitCount,
                            lastSeenMs = phrase.lastSeenMs,
                            timeOfDay = phrase.timeOfDay,
                            cleaned = phrase.cleaned,
                            phonetic = phrase.phonetic,
                            topCandidates = phrase.topCandidates
                        )
                    }
                )
                importedUnmatched++
            }
        }
        BackupRestoreSummary(
            preferencesRestored = parsed.settingsPatch != null,
            memoryRestored = parsed.memorySlots != null,
            unmatchedImported = importedUnmatched,
            warnings = parsed.warnings
        )
    }

    /**
     * Cleanly wipes all user-generated local data (messages, memory, preferences, custom photos,
     * Unmatched Vault, imported shards, reply history) while leaving the locked app name ("Hoor"),
     * bundled launcher icon, and built-in offline packs intact.
     */
    suspend fun wipeLocalDataKeepingIdentity() = withContext(Dispatchers.IO) {
        val current = getSettings()
        deleteInternalImage(current.appearance.customAvatarPath)
        deleteInternalImage(current.appearance.customWallpaperPath)

        // Delete any stray custom images inside internal filesDir
        runCatching {
            context.filesDir.listFiles()?.forEach { file ->
                if (file.isFile && (file.name.startsWith("chat_avatar_") || file.name.startsWith("chat_wallpaper_"))) {
                    file.delete()
                }
            }
        }

        messageDao.clearAll()
        historyDao.clearAll()
        memoryDao.clear()
        unmatchedDao.clearAll()
        replyLineDao.deleteImportedAll()
        stateDao.clearAll()

        // Re-seed clean defaults and welcome message for locked persona Hoor
        ensureSeeded()
    }

    // ── v6 Low-End Performance Guard & Asset Readiness ───────────────────────

    suspend fun archiveOldMessages(keepLatest: Int = 100): Int = withContext(Dispatchers.IO) {
        messageDao.deleteOlderThanKeepLatest(keepLatest.coerceAtLeast(20))
    }

    suspend fun computeStorageHealth(renderedCap: Int, activeTimers: Int): StorageHealthReport =
        withContext(Dispatchers.IO) {
            val dbBase = context.getDatabasePath("ember_chat_v2.db")
            val dbBytes = listOf(
                dbBase,
                File(dbBase.path + "-wal"),
                File(dbBase.path + "-shm")
            ).sumOf { if (it.exists()) it.length() else 0L }

            val mediaBytes = context.filesDir.listFiles()
                ?.filter { it.isFile }
                ?.sumOf { it.length() } ?: 0L

            val res = context.resources
            val pkg = context.packageName
            val lockedIdentityReady = runCatching { res.getString(R.string.app_name) == "Hoor" }.getOrDefault(false)
            val launcherIconReady = res.getIdentifier("ic_launcher", "mipmap", pkg) != 0 &&
                res.getIdentifier("ic_ember_launcher_fg", "drawable", pkg) != 0
            val avatarReady = res.getIdentifier("img_hoor_avatar", "drawable", pkg) != 0
            val wallpaperReady = res.getIdentifier("img_chat_wallpaper", "drawable", pkg) != 0

            StorageHealthReport(
                dbBytes = dbBytes,
                mediaBytes = mediaBytes,
                totalMessages = messageDao.countAll(),
                renderedCap = renderedCap,
                totalBankLines = replyLineDao.countAll(),
                unmatchedCount = unmatchedDao.getAll().size,
                activeTimers = activeTimers,
                lockedIdentityReady = lockedIdentityReady,
                launcherIconReady = launcherIconReady,
                avatarAssetsReady = avatarReady,
                wallpaperAssetsReady = wallpaperReady
            )
        }

    private fun ChatStateEntity.toSettings(): PersistedChatSettings {
        val moods = recentMoodsCsv.split(",").filter { it.isNotBlank() }.map { Mood.fromKey(it) }
        val scenario = activeScenarioId?.let { id ->
            runCatching { ScenarioId.valueOf(id) }.getOrNull()?.let { scId ->
                ActiveScenarioState(scId, activeScenarioTurn.coerceAtLeast(1), activeScenarioBranch)
            }
        }
        return PersistedChatSettings(
            recentMoods = moods,
            lastBotCategory = Mood.fromKey(lastBotCategory),
            lastBotText = lastBotText,
            lastUserText = lastUserText,
            activeScenario = scenario,
            timeOverride = TimeOfDay.fromKey(timeOverrideKey),
            delaySpeed = DelaySpeed.fromStorage(delaySpeedName),
            darkTheme = darkTheme,
            bondPoints = bondPoints,
            showBondMeter = showBondMeter,
            lastChatEpochMs = lastChatEpochMs,
            lastChatDayKey = lastChatDayKey,
            dailyStreak = dailyStreak,
            lastMood = Mood.fromKey(lastMoodKey),
            duplicatesSkippedTotal = duplicatesSkippedTotal,
            draftText = draftText,
            appearance = ChatAppearance(
                bubbleTheme = ChatBubbleTheme.fromKey(chatThemeKey),
                wallpaperPreset = WallpaperPreset.fromKey(wallpaperPresetKey),
                customWallpaperPath = customWallpaperPath,
                wallpaperDim = wallpaperDim.coerceIn(0f, 0.85f),
                wallpaperBlurDp = wallpaperBlurDp.coerceIn(0f, 20f),
                avatarPreset = AvatarPreset.fromKey(avatarPresetKey),
                customAvatarPath = customAvatarPath
            ),
            pendingIcebreaker = IcebreakerField.fromKey(pendingIcebreakerKey),
            icebreakerDismissed = icebreakerDismissed,
            coachModeEnabled = coachModeEnabled,
            coachLevel = CoachLevel.fromKey(coachLevelKey),
            coachLessonIndex = coachLessonIndex.coerceAtLeast(0),
            coachRetryTarget = coachRetryTarget,
            termsAccepted = termsAccepted
        )
    }

    private fun ReplyLine.toEntity(): ReplyLineEntity = ReplyLineEntity(
        id = id,
        text = text,
        category = category,
        keywords = keywords,
        timeOfDay = timeOfDay,
        language = language,
        tone = tone,
        shardName = shardName,
        isBuiltin = isBuiltin,
        normalizedHash = normalizedHash
    )

    private fun ReplyLineEntity.toDomain(): ReplyLine = ReplyLine(
        id = id,
        text = text,
        category = category,
        keywords = keywords,
        timeOfDay = timeOfDay,
        language = language,
        tone = tone,
        shardName = shardName,
        isBuiltin = isBuiltin,
        normalizedHash = normalizedHash
    )
}
