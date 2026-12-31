package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.bank.CoachLessonBank
import com.example.data.model.AvatarPreset
import com.example.data.model.BondLevel
import com.example.data.model.BubbleFeedback
import com.example.data.model.CategoryCount
import com.example.data.model.ChatAppearance
import com.example.data.model.ChatAuditSuiteReport
import com.example.data.model.ChatMessage
import com.example.data.model.CoachLesson
import com.example.data.model.CoachLevel
import com.example.data.model.DelaySpeed
import com.example.data.model.IcebreakerField
import com.example.data.model.ImportSummary
import com.example.data.model.LanguageCount
import com.example.data.model.MatchDebugTrace
import com.example.data.model.WallpaperPreset
import com.example.data.model.MemoryExtractionHint
import com.example.data.model.MemorySlots
import com.example.data.model.MessageSender
import com.example.data.model.MessageStatus
import com.example.data.model.PresenceStage
import com.example.data.model.RegressionSuiteReport
import com.example.data.model.ReplyLine
import com.example.data.model.ScenarioId
import com.example.data.model.ShardSplitMode
import com.example.data.model.ShardStudioAuditReport
import com.example.data.model.ShardSummary
import com.example.data.model.StorageHealthReport
import com.example.data.model.TimeOfDay
import com.example.data.model.TranscriptAuditSummary
import com.example.data.model.UnmatchedPhrase
import com.example.data.repository.ChatRepository
import com.example.data.repository.PersistedChatSettings
import com.example.engine.ChatAuditRunner
import com.example.engine.ConversationEngine
import com.example.engine.EnglishCoachEngine
import com.example.engine.PersonaQaAndIcebreakerEngine
import com.example.engine.RegressionTestRunner
import com.example.engine.TranscriptAuditAnalyzer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EmberUiState(
    val messages: List<ChatMessage> = emptyList(),
    val memory: MemorySlots = MemorySlots(),
    val settings: PersistedChatSettings = PersistedChatSettings(),
    val draftText: String = "",
    val effectiveTimeOfDay: TimeOfDay = TimeOfDay.EVENING,
    val presenceStage: PresenceStage = PresenceStage.ONLINE,
    val queuedPendingCount: Int = 0,
    val totalLines: Int = 0,
    val historyCount: Int = 0,
    val maxHistoryWindow: Int = 150,
    val shards: List<ShardSummary> = emptyList(),
    val categories: List<CategoryCount> = emptyList(),
    val languages: List<LanguageCount> = emptyList(),
    val unmatchedPhrases: List<UnmatchedPhrase> = emptyList(),
    val bankPreviewLines: List<ReplyLine> = emptyList(),
    val bankSearchQuery: String = "",
    val selectedBankCategory: String = "all",
    val pendingMemoryHint: MemoryExtractionHint? = null,
    val lastImportSummary: ImportSummary? = null,
    val lastDebugTrace: MatchDebugTrace? = null,
    val isImporting: Boolean = false,
    val isReady: Boolean = false,
    // v6 Shard Studio, Regression Tester, Backup & Performance Guard
    val lastAuditReport: ShardStudioAuditReport? = null,
    val isAuditing: Boolean = false,
    val lastRegressionReport: RegressionSuiteReport? = null,
    val isRunningRegression: Boolean = false,
    val storageHealth: StorageHealthReport = StorageHealthReport(),
    val renderedBubbleCap: Int = 80,
    val expandedOlderCount: Int = 0,
    // v7 Chat Audit & Reply Quality Pack
    val lastChatAuditReport: ChatAuditSuiteReport? = null,
    val isRunningChatAudit: Boolean = false,
    val transcriptWindowSize: Int = 30,
    val transcriptAudit: TranscriptAuditSummary = TranscriptAuditSummary(
        windowRequested = 30,
        totalAudited = 0,
        userMessages = 0,
        botMessages = 0,
        fallbackCount = 0,
        fallbackRatePct = 0,
        goodCount = 0,
        offToneCount = 0,
        queuedReviewCount = 0,
        moodDistribution = emptyList(),
        recentOffTonePreviews = emptyList()
    ),
    // v7.2 Love + Gentle Spoken English Coach
    val coachLessons: List<CoachLesson> = emptyList()
)

class ChatViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ChatRepository(application)
    private val engine = ConversationEngine()

    private val _uiState = MutableStateFlow(EmberUiState())
    val uiState: StateFlow<EmberUiState> = _uiState.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>()
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private var cachedBank: List<ReplyLine> = emptyList()
    private var replyJob: Job? = null
    private var draftSaveJob: Job? = null

    // Stale-timer cancellation + rapid follow-up merge buffer
    private var activeTurnToken: Long = 0L
    private val pendingTexts = mutableListOf<String>()
    private val pendingMessageIds = mutableListOf<Long>()

    init {
        viewModelScope.launch {
            val checkIn = repository.ensureSeeded()
            var initialSettings = repository.getSettings()
            val initialMemory = repository.getMemory()
            if (!initialSettings.icebreakerDismissed && initialSettings.pendingIcebreaker == null) {
                val nextMissing = PersonaQaAndIcebreakerEngine.nextMissingField(initialMemory)
                initialSettings = initialSettings.copy(
                    pendingIcebreaker = nextMissing,
                    icebreakerDismissed = nextMissing == null
                )
                repository.saveSettings(initialSettings)
            }
            cachedBank = repository.getAllLines()
            val loadedCoachLessons = CoachLessonBank.loadFromAssets(getApplication())
            updateFilteredBank()
            _uiState.update { it.copy(draftText = initialSettings.draftText, coachLessons = loadedCoachLessons) }

            if (checkIn != null) {
                val memory = repository.getMemory()
                val tod = repository.effectiveTimeOfDay(initialSettings.timeOverride)
                val greeting = engine.buildReturnCheckIn(
                    elapsedMillis = checkIn.elapsedMillis,
                    lastMood = checkIn.lastMood,
                    dailyStreak = checkIn.dailyStreak,
                    timeOfDay = tod,
                    memory = memory,
                    bondPoints = initialSettings.bondPoints
                )
                repository.insertMessage(
                    ChatMessage(
                        text = greeting,
                        sender = MessageSender.BOT,
                        timestamp = System.currentTimeMillis(),
                        moodTag = "Check-in",
                        scenarioTag = if (checkIn.dailyStreak >= 2) "Day ${checkIn.dailyStreak} Streak" else "Welcome Back",
                        sourceShard = "return_checkin_v3"
                    )
                )
                repository.saveSettings(initialSettings.copy(lastBotText = greeting))
            }

            val health = repository.computeStorageHealth(
                renderedCap = _uiState.value.renderedBubbleCap,
                activeTimers = if (replyJob?.isActive == true) 1 else 0
            )
            _uiState.update { it.copy(isReady = true, storageHealth = health) }
        }

        viewModelScope.launch {
            combine(
                repository.messagesFlow,
                repository.memoryFlow,
                repository.settingsFlow,
                repository.totalLinesFlow,
                repository.historyCountFlow
            ) { messages, memory, settings, totalLines, historyCount ->
                val cur = _uiState.value
                cur.copy(
                    messages = messages,
                    memory = memory,
                    settings = settings,
                    effectiveTimeOfDay = repository.effectiveTimeOfDay(settings.timeOverride),
                    totalLines = totalLines,
                    historyCount = historyCount,
                    transcriptAudit = TranscriptAuditAnalyzer.analyze(
                        messages = messages,
                        windowSize = cur.transcriptWindowSize,
                        queuedReviewCount = cur.unmatchedPhrases.size
                    )
                )
            }.collect { next ->
                _uiState.value = next
            }
        }

        viewModelScope.launch {
            combine(
                repository.shardsFlow,
                repository.categoryCountsFlow,
                repository.languageCountsFlow,
                repository.unmatchedFlow
            ) { shards, categories, languages, unmatched ->
                listOf(shards, categories, languages, unmatched)
            }.collect { tuple ->
                @Suppress("UNCHECKED_CAST")
                val unmatchedList = tuple[3] as List<UnmatchedPhrase>
                _uiState.update {
                    it.copy(
                        shards = tuple[0] as List<ShardSummary>,
                        categories = tuple[1] as List<CategoryCount>,
                        languages = tuple[2] as List<LanguageCount>,
                        unmatchedPhrases = unmatchedList,
                        transcriptAudit = TranscriptAuditAnalyzer.analyze(
                            messages = it.messages,
                            windowSize = it.transcriptWindowSize,
                            queuedReviewCount = unmatchedList.size
                        )
                    )
                }
            }
        }
    }

    fun updateDraft(newDraft: String) {
        _uiState.update { it.copy(draftText = newDraft) }
        draftSaveJob?.cancel()
        draftSaveJob = viewModelScope.launch {
            delay(220L)
            repository.saveDraft(newDraft)
        }
    }

    fun sendMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty()) return

        // Clear persisted draft immediately on send
        draftSaveJob?.cancel()
        _uiState.update { it.copy(draftText = "") }

        // Cancel any in-flight staged Reading/Thinking/Typing timers cleanly
        replyJob?.cancel()
        val myToken = ++activeTurnToken

        replyJob = viewModelScope.launch {
            try {
                repository.saveDraft("")

                val userMsgId = repository.insertMessage(
                    ChatMessage(
                        text = text,
                        sender = MessageSender.USER,
                        timestamp = System.currentTimeMillis(),
                        status = MessageStatus.SENT
                    )
                )

                // Merge with any previously pending rapid follow-up message(s) so replies never race
                pendingTexts.add(text)
                pendingMessageIds.add(userMsgId)
                val mergedText = pendingTexts.joinToString(" ").trim()
                val batchIds = pendingMessageIds.toList()
                val latestId = batchIds.last()
                val latestSnippet = text.take(90)
                val isMergedBatch = batchIds.size > 1

                _uiState.update { it.copy(queuedPendingCount = batchIds.size) }

                val settings = repository.getSettings()
                val memory = repository.getMemory()
                val context = repository.buildContextSnapshot(settings)
                val recentHashes = repository.getRecentHistoryHashes(engine.maxNoRepeatWindow)
                if (cachedBank.isEmpty()) {
                    cachedBank = repository.getAllLines()
                }

                // Step 1: SENT -> DELIVERED receipt realism
                delay(engine.calculateDeliveredDelay(settings.delaySpeed.multiplier))
                if (myToken != activeTurnToken) return@launch
                batchIds.forEach { repository.markMessageDelivered(it) }

                // Step 2: Generate coherent reply for the merged batch
                val icebreakerAllowed = !settings.icebreakerDismissed && settings.activeScenario == null && !settings.coachModeEnabled
                val result = engine.generateReply(
                    userText = mergedText,
                    bank = cachedBank,
                    context = context,
                    memory = memory,
                    recentHashes = recentHashes,
                    bondPoints = settings.bondPoints,
                    pendingIcebreaker = settings.pendingIcebreaker,
                    icebreakerAllowed = icebreakerAllowed,
                    coachModeEnabled = settings.coachModeEnabled,
                    coachLevel = settings.coachLevel,
                    coachLessonIndex = settings.coachLessonIndex,
                    coachRetryTarget = settings.coachRetryTarget,
                    coachLessons = _uiState.value.coachLessons
                )

                if (result.updatedMemory != null) {
                    repository.saveMemory(result.updatedMemory)
                } else if (result.extractionHint != null) {
                    _uiState.update { it.copy(pendingMemoryHint = result.extractionHint) }
                }

                // Step 3: Staged presence Reading... -> Thinking... -> Typing...
                val (readMs, thinkMs, typeMs) = engine.calculateStagedDelays(
                    replyText = result.bubbles.firstOrNull() ?: result.text,
                    speedMultiplier = settings.delaySpeed.multiplier
                )

                _uiState.update { it.copy(presenceStage = PresenceStage.READING) }
                delay(readMs)
                if (myToken != activeTurnToken) return@launch

                // Mark all queued messages READ and optionally attach reaction badge on latest
                batchIds.forEach { repository.markMessageRead(it) }
                if (result.userReactionEmoji != null) {
                    repository.attachReaction(latestId, result.userReactionEmoji)
                }

                _uiState.update { it.copy(presenceStage = PresenceStage.THINKING) }
                delay(thinkMs)
                if (myToken != activeTurnToken) return@launch

                _uiState.update { it.copy(presenceStage = PresenceStage.TYPING) }
                delay(typeMs)
                if (myToken != activeTurnToken) return@launch

                // Clear pending queue right before delivering final reply
                pendingTexts.clear()
                pendingMessageIds.clear()
                _uiState.update { it.copy(queuedPendingCount = 0) }

                // Log truly unmatched user phrases to the Unmatched Vault for future shard batches
                if (result.isUnmatched) {
                    repository.recordUnmatchedPhrase(
                        rawPhrase = mergedText,
                        normalized = engine.normalizeInput(mergedText),
                        timeOfDay = context.effectiveTimeOfDay,
                        cleaned = result.unmatchedCleaned,
                        phonetic = result.unmatchedPhonetic,
                        topCandidates = result.unmatchedTopCandidates
                    )
                }

                val scenarioTag = when {
                    result.coachExited -> "Coach Off · Free Chat"
                    result.coachPausedForMood -> "Coach Paused · Listening"
                    result.isCoachReply && result.coachCompletedAttempt -> "Coach · Nice Try!"
                    result.isCoachReply -> "Coach · ${settings.coachLevel.shortLabel}"
                    result.scenarioCompleted -> "Thread Complete"
                    result.scenarioExitedEarly -> "Free Chat"
                    result.nextScenario != null -> "${result.nextScenario.scenarioId.title} · ${result.nextScenario.turn}/${result.nextScenario.scenarioId.totalTurns}"
                    else -> null
                }

                val attachQuote = result.shouldAttachQuote || isMergedBatch || result.isScenarioReply && settings.activeScenario?.scenarioId == ScenarioId.APOLOGY_MAKEUP
                val bubbles = result.bubbles.ifEmpty { listOf(result.text) }

                bubbles.forEachIndexed { idx, bubbleText ->
                    if (idx > 0) {
                        _uiState.update { it.copy(presenceStage = PresenceStage.TYPING) }
                        delay(engine.calculateFollowUpBubbleDelay(bubbleText, settings.delaySpeed.multiplier))
                        if (myToken != activeTurnToken) return@launch
                    }
                    repository.insertMessage(
                        ChatMessage(
                            text = bubbleText,
                            sender = MessageSender.BOT,
                            timestamp = System.currentTimeMillis(),
                            status = MessageStatus.READ,
                            moodTag = when {
                                result.isCoachReply && !result.coachExited -> "Coach"
                                result.isFollowUp -> "Follow-up"
                                else -> result.selectedCategory.label
                            },
                            scenarioTag = if (idx == 0) scenarioTag else null,
                            sourceShard = result.sourceShard,
                            quotedMessageId = if (idx == 0 && attachQuote) latestId else null,
                            quotedText = if (idx == 0 && attachQuote) latestSnippet else null,
                            quotedSender = if (idx == 0 && attachQuote) "You" else null
                        )
                    )
                }

                repository.recordUsedReplyHash(
                    hash = result.lineHash,
                    category = result.selectedCategory.key,
                    keepCount = engine.maxNoRepeatWindow
                )

                val oldBondLevel = BondLevel.fromPoints(settings.bondPoints)
                val newBondPoints = settings.bondPoints + result.bondPointsEarned
                val newBondLevel = BondLevel.fromPoints(newBondPoints)

                val nextIcebreakerDismissed = when {
                    result.icebreakerSkipped -> true
                    icebreakerAllowed && settings.pendingIcebreaker != null && result.nextPendingIcebreaker == null -> true
                    else -> settings.icebreakerDismissed
                }

                val nextCoachEnabled = when {
                    result.coachExited -> false
                    result.coachPausedForMood -> false
                    else -> settings.coachModeEnabled
                }

                repository.saveSettings(
                    settings.copy(
                        recentMoods = result.updatedRecentMoods,
                        lastBotCategory = result.selectedCategory,
                        lastBotText = bubbles.last(),
                        lastUserText = mergedText,
                        activeScenario = result.nextScenario,
                        bondPoints = newBondPoints,
                        lastChatEpochMs = System.currentTimeMillis(),
                        lastMood = result.detectedUserMood,
                        pendingIcebreaker = if (result.icebreakerSkipped) null else result.nextPendingIcebreaker,
                        icebreakerDismissed = nextIcebreakerDismissed,
                        coachModeEnabled = nextCoachEnabled,
                        coachLevel = result.nextCoachLevel ?: settings.coachLevel,
                        coachLessonIndex = result.nextCoachLessonIndex ?: settings.coachLessonIndex,
                        coachRetryTarget = result.nextCoachRetryTarget ?: settings.coachRetryTarget
                    )
                )

                if (result.coachPausedForMood) {
                    _toastMessage.emit("Coach paused while you vent — I'm just here listening 🧡")
                } else if (result.profileUpdateLabels.isNotEmpty()) {
                    _toastMessage.emit("Saved ${result.profileUpdateLabels.joinToString(", ")}")
                } else if (newBondLevel.level > oldBondLevel.level && settings.showBondMeter) {
                    _toastMessage.emit("Vibe level reached Lv ${newBondLevel.level}: ${newBondLevel.title}")
                }

                if (result.scenarioCompleted) {
                    repository.insertMessage(
                        ChatMessage(
                            text = "Mini scenario wrapped cleanly — you're back in free chat.",
                            sender = MessageSender.SYSTEM,
                            timestamp = System.currentTimeMillis() + 10
                        )
                    )
                }

                _uiState.update { it.copy(presenceStage = PresenceStage.ONLINE) }
            } catch (_: CancellationException) {
                // Intentionally cancelled by a rapid follow-up message — keep merged batch alive!
            }
        }
    }

    fun startScenario(scenarioId: ScenarioId) {
        replyJob?.cancel()
        pendingTexts.clear()
        pendingMessageIds.clear()
        _uiState.update { it.copy(queuedPendingCount = 0) }
        val myToken = ++activeTurnToken

        replyJob = viewModelScope.launch {
            val settings = repository.getSettings()
            val memory = repository.getMemory()
            val context = repository.buildContextSnapshot(settings)

            repository.insertMessage(
                ChatMessage(
                    text = "Started thread: ${scenarioId.title} (${scenarioId.totalTurns} turns)",
                    sender = MessageSender.SYSTEM,
                    timestamp = System.currentTimeMillis()
                )
            )

            _uiState.update { it.copy(presenceStage = PresenceStage.TYPING) }
            delay((500L * settings.delaySpeed.multiplier).toLong().coerceAtLeast(80L))
            if (myToken != activeTurnToken) return@launch

            val started = engine.startScenarioDirectly(scenarioId, memory, context)
            repository.insertMessage(
                ChatMessage(
                    text = started.text,
                    sender = MessageSender.BOT,
                    timestamp = System.currentTimeMillis(),
                    moodTag = started.selectedCategory.label,
                    scenarioTag = "${scenarioId.title} · 1/${scenarioId.totalTurns}",
                    sourceShard = started.sourceShard
                )
            )

            repository.saveSettings(
                settings.copy(
                    recentMoods = started.updatedRecentMoods,
                    lastBotCategory = started.selectedCategory,
                    lastBotText = started.text,
                    activeScenario = started.nextScenario,
                    lastChatEpochMs = System.currentTimeMillis()
                )
            )
            _uiState.update { it.copy(presenceStage = PresenceStage.ONLINE) }
        }
    }

    fun exitActiveScenario() {
        viewModelScope.launch {
            val settings = repository.getSettings()
            if (settings.activeScenario == null) return@launch
            val title = settings.activeScenario.scenarioId.title
            repository.saveSettings(settings.copy(activeScenario = null))
            repository.insertMessage(
                ChatMessage(
                    text = "Exited \"$title\" — back to free chat.",
                    sender = MessageSender.SYSTEM,
                    timestamp = System.currentTimeMillis()
                )
            )
            _toastMessage.emit("Back to free chat")
        }
    }

    fun triggerReturnCheckInPreview() {
        viewModelScope.launch {
            val settings = repository.getSettings()
            val memory = repository.getMemory()
            val tod = repository.effectiveTimeOfDay(settings.timeOverride)
            val simulatedGapMs = 14L * 60L * 60L * 1000L
            val msg = engine.buildReturnCheckIn(
                elapsedMillis = simulatedGapMs,
                lastMood = settings.lastMood,
                dailyStreak = settings.dailyStreak.coerceAtLeast(2),
                timeOfDay = tod,
                memory = memory,
                bondPoints = settings.bondPoints
            )
            repository.insertMessage(
                ChatMessage(
                    text = msg,
                    sender = MessageSender.BOT,
                    timestamp = System.currentTimeMillis(),
                    moodTag = "Check-in",
                    scenarioTag = "Return Preview",
                    sourceShard = "return_checkin_v3"
                )
            )
            repository.saveSettings(settings.copy(lastBotText = msg))
            _toastMessage.emit("Sent sample return check-in to Chat")
        }
    }

    fun setTimeOverride(override: TimeOfDay) {
        viewModelScope.launch {
            val current = repository.getSettings()
            repository.saveSettings(current.copy(timeOverride = override))
            val effective = repository.effectiveTimeOfDay(override)
            val label = if (override == TimeOfDay.AUTO) "Auto (${effective.label})" else override.label
            _toastMessage.emit("Tone time set to $label")
        }
    }

    fun setDelaySpeed(speed: DelaySpeed) {
        viewModelScope.launch {
            val current = repository.getSettings()
            repository.saveSettings(current.copy(delaySpeed = speed))
            _toastMessage.emit("Pace mode: ${speed.label}")
        }
    }

    fun toggleShowBondMeter() {
        viewModelScope.launch {
            val current = repository.getSettings()
            repository.saveSettings(current.copy(showBondMeter = !current.showBondMeter))
        }
    }

    fun resetBondLevel() {
        viewModelScope.launch {
            val current = repository.getSettings()
            repository.saveSettings(current.copy(bondPoints = 0))
            _toastMessage.emit("Bond / Vibe meter reset to Level 1")
        }
    }

    fun toggleDarkTheme() {
        viewModelScope.launch {
            val current = repository.getSettings()
            repository.saveSettings(current.copy(darkTheme = !current.darkTheme))
        }
    }

    fun updateAppearance(appearance: ChatAppearance) {
        viewModelScope.launch {
            repository.saveAppearance(appearance)
        }
    }

    fun saveUserDisplayName(name: String, nickname: String) {
        viewModelScope.launch {
            val current = repository.getMemory()
            repository.saveMemory(current.copy(name = name.trim(), nickname = nickname.trim()))
            _toastMessage.emit("Display name updated")
        }
    }

    fun pickCustomAvatar(uri: Uri) {
        viewModelScope.launch {
            try {
                val current = repository.getSettings()
                val path = repository.copyUriToInternalImage(
                    uri = uri,
                    prefix = "chat_avatar",
                    previousPath = current.appearance.customAvatarPath
                )
                repository.saveAppearance(
                    current.appearance.copy(
                        avatarPreset = AvatarPreset.CUSTOM_PHOTO,
                        customAvatarPath = path
                    )
                )
                _toastMessage.emit("In-chat avatar updated")
            } catch (e: Exception) {
                _toastMessage.emit("Could not save avatar: ${e.message ?: "Read error"}")
            }
        }
    }

    fun resetCustomAvatar() {
        viewModelScope.launch {
            val current = repository.getSettings()
            repository.deleteInternalImage(current.appearance.customAvatarPath)
            repository.saveAppearance(
                current.appearance.copy(
                    avatarPreset = AvatarPreset.HOOR_PORTRAIT,
                    customAvatarPath = ""
                )
            )
            _toastMessage.emit("In-chat avatar reset to Hoor")
        }
    }

    fun pickCustomWallpaper(uri: Uri) {
        viewModelScope.launch {
            try {
                val current = repository.getSettings()
                val path = repository.copyUriToInternalImage(
                    uri = uri,
                    prefix = "chat_wallpaper",
                    previousPath = current.appearance.customWallpaperPath
                )
                repository.saveAppearance(
                    current.appearance.copy(
                        wallpaperPreset = WallpaperPreset.CUSTOM_IMAGE,
                        customWallpaperPath = path
                    )
                )
                _toastMessage.emit("Chat wallpaper updated")
            } catch (e: Exception) {
                _toastMessage.emit("Could not save wallpaper: ${e.message ?: "Read error"}")
            }
        }
    }

    fun resetCustomWallpaper() {
        viewModelScope.launch {
            val current = repository.getSettings()
            repository.deleteInternalImage(current.appearance.customWallpaperPath)
            repository.saveAppearance(
                current.appearance.copy(
                    wallpaperPreset = WallpaperPreset.MIDNIGHT_DOODLES,
                    customWallpaperPath = ""
                )
            )
            _toastMessage.emit("Wallpaper reset to default")
        }
    }

    fun saveMemory(memory: MemorySlots) {
        viewModelScope.launch {
            repository.saveMemory(memory)
            val current = repository.getSettings()
            repository.saveSettings(current.copy(bondPoints = current.bondPoints + 2))
            _toastMessage.emit("Memory slots saved locally")
        }
    }

    fun applyMemoryHint() {
        val hint = _uiState.value.pendingMemoryHint ?: return
        viewModelScope.launch {
            val current = repository.getMemory()
            val updated = when (hint.slot) {
                "name" -> current.copy(name = hint.value)
                "nickname" -> current.copy(nickname = hint.value)
                "favoriteDrink" -> current.copy(favoriteDrink = hint.value)
                "currentVibe" -> current.copy(currentVibe = hint.value)
                else -> current
            }
            repository.saveMemory(updated)
            _uiState.update { it.copy(pendingMemoryHint = null) }
            _toastMessage.emit("Saved to local memory")
        }
    }

    fun dismissMemoryHint() {
        _uiState.update { it.copy(pendingMemoryHint = null) }
    }

    fun skipIcebreaker() {
        viewModelScope.launch {
            val current = repository.getSettings()
            repository.saveSettings(
                current.copy(
                    pendingIcebreaker = null,
                    icebreakerDismissed = true
                )
            )
            _toastMessage.emit("Intro skipped — you can restart it anytime in Memory")
        }
    }

    // ── v7.2 Love + Gentle Spoken English Coach actions ──────────────────────

    fun toggleCoachMode() {
        viewModelScope.launch {
            val current = repository.getSettings()
            val nextEnabled = !current.coachModeEnabled
            val lessons = _uiState.value.coachLessons.ifEmpty { CoachLessonBank.loadFromAssets(getApplication()) }
            if (_uiState.value.coachLessons.isEmpty()) {
                _uiState.update { it.copy(coachLessons = lessons) }
            }
            repository.saveSettings(
                current.copy(
                    coachModeEnabled = nextEnabled,
                    coachRetryTarget = "",
                    activeScenario = if (nextEnabled) null else current.activeScenario
                )
            )
            if (nextEnabled) {
                val activeLesson = EnglishCoachEngine.getCurrentLesson(lessons, current.coachLevel, current.coachLessonIndex)
                repository.insertMessage(
                    ChatMessage(
                        text = "Gentle English Coach is on (${current.coachLevel.shortLabel}). ${activeLesson.promptEn}\nHint: ${activeLesson.romanUrduHint}",
                        sender = MessageSender.BOT,
                        timestamp = System.currentTimeMillis(),
                        moodTag = "Coach",
                        scenarioTag = "Coach · ${current.coachLevel.shortLabel}",
                        sourceShard = "gentle_english_coach_v1"
                    )
                )
                _toastMessage.emit("Gentle Coach on · Say \"skip\" anytime for normal chat")
            } else {
                _toastMessage.emit("Coach paused — back to normal chat")
            }
        }
    }

    fun selectCoachLevel(level: CoachLevel) {
        viewModelScope.launch {
            val current = repository.getSettings()
            repository.saveSettings(
                current.copy(
                    coachLevel = level,
                    coachLessonIndex = 0,
                    coachRetryTarget = ""
                )
            )
            _toastMessage.emit("Coach level: ${level.title}")
        }
    }

    fun nextCoachLesson() {
        viewModelScope.launch {
            val current = repository.getSettings()
            val lessons = _uiState.value.coachLessons.ifEmpty { CoachLessonBank.fallbackLessons() }
            val (nextLv, nextIdx) = EnglishCoachEngine.advanceLessonPosition(lessons, current.coachLevel, current.coachLessonIndex)
            repository.saveSettings(
                current.copy(
                    coachLevel = nextLv,
                    coachLessonIndex = nextIdx,
                    coachRetryTarget = ""
                )
            )
            val nextLesson = EnglishCoachEngine.getCurrentLesson(lessons, nextLv, nextIdx)
            repository.insertMessage(
                ChatMessage(
                    text = "Next prompt (${nextLv.shortLabel}): ${nextLesson.promptEn}\nHint: ${nextLesson.romanUrduHint}",
                    sender = MessageSender.BOT,
                    timestamp = System.currentTimeMillis(),
                    moodTag = "Coach",
                    scenarioTag = "Coach · ${nextLv.shortLabel}",
                    sourceShard = "gentle_english_coach_v1"
                )
            )
        }
    }

    fun skipCoachToNormalChat() {
        viewModelScope.launch {
            val current = repository.getSettings()
            if (!current.coachModeEnabled) return@launch
            repository.saveSettings(
                current.copy(
                    coachModeEnabled = false,
                    coachRetryTarget = ""
                )
            )
            repository.insertMessage(
                ChatMessage(
                    text = "Coach Mode paused — back to normal chat whenever you want. 🧡",
                    sender = MessageSender.SYSTEM,
                    timestamp = System.currentTimeMillis()
                )
            )
            _toastMessage.emit("Back to normal chat")
        }
    }

    fun restartIcebreaker() {
        viewModelScope.launch {
            val memory = repository.getMemory()
            val nextField = PersonaQaAndIcebreakerEngine.nextMissingField(memory) ?: IcebreakerField.NAME
            val current = repository.getSettings()
            repository.saveSettings(
                current.copy(
                    pendingIcebreaker = nextField,
                    icebreakerDismissed = false
                )
            )
            _toastMessage.emit("Guided intro ready in Chat (${nextField.label})")
        }
    }

    fun forgetAllMemory() {
        viewModelScope.launch {
            repository.forgetAllMemory()
            val current = repository.getSettings()
            repository.saveSettings(
                current.copy(
                    pendingIcebreaker = IcebreakerField.NAME,
                    icebreakerDismissed = false
                )
            )
            _uiState.update { it.copy(pendingMemoryHint = null) }
            _toastMessage.emit("All memory slots cleared")
        }
    }

    fun clearChat() {
        replyJob?.cancel()
        pendingTexts.clear()
        pendingMessageIds.clear()
        activeTurnToken++
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    presenceStage = PresenceStage.ONLINE,
                    pendingMemoryHint = null,
                    queuedPendingCount = 0
                )
            }
            repository.clearConversation()
            _toastMessage.emit("Conversation cleared")
        }
    }

    fun importJsonFile(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true) }
            try {
                val fileName = resolveFileName(uri)
                val summary = repository.importJsonFromUri(uri, fileName)
                cachedBank = repository.getAllLines()
                updateFilteredBank()
                _uiState.update { it.copy(lastImportSummary = summary, isImporting = false) }
                _toastMessage.emit("Imported ${summary.added} lines (${summary.duplicatesSkipped} dupes, ${summary.invalidSkipped} invalid)")
            } catch (e: Exception) {
                _uiState.update { it.copy(isImporting = false) }
                _toastMessage.emit("Import failed: ${e.message ?: "Invalid JSON"}")
            }
        }
    }

    fun importPastedJson(rawJson: String, shardName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true) }
            try {
                val summary = repository.importRawJson(rawJson, shardName.ifBlank { "pasted_shard" })
                cachedBank = repository.getAllLines()
                updateFilteredBank()
                _uiState.update { it.copy(lastImportSummary = summary, isImporting = false) }
                _toastMessage.emit("Merged ${summary.added} lines (${summary.invalidSkipped} invalid skipped)")
            } catch (e: Exception) {
                _uiState.update { it.copy(isImporting = false) }
                _toastMessage.emit("Import failed: ${e.message ?: "Invalid JSON"}")
            }
        }
    }

    fun exportBank(uri: Uri, importedOnly: Boolean) {
        viewModelScope.launch {
            try {
                val count = repository.exportJsonToUri(uri, importedOnly)
                val label = if (importedOnly) "imported lines" else "clean bundle lines"
                _toastMessage.emit("Exported $count $label")
            } catch (e: Exception) {
                _toastMessage.emit("Export failed: ${e.message ?: "Write error"}")
            }
        }
    }

    fun exportUnmatchedVault(uri: Uri) {
        viewModelScope.launch {
            try {
                val count = repository.exportUnmatchedVaultToUri(uri)
                _toastMessage.emit("Exported $count unmatched phrases")
            } catch (e: Exception) {
                _toastMessage.emit("Vault export failed: ${e.message ?: "Write error"}")
            }
        }
    }

    fun deleteUnmatchedPhrase(id: Long) {
        viewModelScope.launch {
            repository.deleteUnmatchedPhrase(id)
        }
    }

    fun clearUnmatchedVault() {
        viewModelScope.launch {
            repository.clearUnmatchedVault()
            _toastMessage.emit("Unmatched Vault cleared")
        }
    }

    fun deleteShard(shardName: String) {
        viewModelScope.launch {
            val deleted = repository.deleteImportedShard(shardName)
            cachedBank = repository.getAllLines()
            updateFilteredBank()
            _toastMessage.emit("Removed $deleted lines from $shardName")
        }
    }

    fun resetNoRepeatHistory() {
        viewModelScope.launch {
            repository.resetReplyHistory()
            _toastMessage.emit("No-repeat history window reset")
        }
    }

    fun runMatcherDebug(testPhrase: String) {
        val phrase = testPhrase.trim()
        if (phrase.isEmpty()) return
        viewModelScope.launch {
            val settings = repository.getSettings()
            val memory = repository.getMemory()
            val context = repository.buildContextSnapshot(settings)
            val recentHashes = repository.getRecentHistoryHashes(engine.maxNoRepeatWindow)
            if (cachedBank.isEmpty()) {
                cachedBank = repository.getAllLines()
            }
            val trace = engine.debugMatch(
                testPhrase = phrase,
                bank = cachedBank,
                context = context,
                memory = memory,
                recentHashes = recentHashes,
                bondPoints = settings.bondPoints
            )
            _uiState.update { it.copy(lastDebugTrace = trace) }
        }
    }

    fun onBankSearchChange(query: String) {
        _uiState.update { it.copy(bankSearchQuery = query) }
        updateFilteredBank()
    }

    fun onBankCategorySelect(category: String) {
        _uiState.update { it.copy(selectedBankCategory = category) }
        updateFilteredBank()
    }

    // ── v6 Shard Studio ──────────────────────────────────────────────────────

    fun runShardStudioAudit() {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuditing = true) }
            val report = repository.auditBank()
            _uiState.update { it.copy(lastAuditReport = report, isAuditing = false) }
            val near = report.nearDuplicates.size
            _toastMessage.emit("Audit done: ${report.exactDuplicates} exact, $near near-dupes, ${report.brokenEntries.size} broken")
        }
    }

    fun removeNearDuplicatesFromBank() {
        val report = _uiState.value.lastAuditReport ?: return
        if (report.nearDuplicates.isEmpty()) return
        viewModelScope.launch {
            val removed = repository.removeNearDuplicates(report)
            cachedBank = repository.getAllLines()
            updateFilteredBank()
            val refreshed = repository.auditBank()
            _uiState.update { it.copy(lastAuditReport = refreshed) }
            refreshStorageHealth()
            _toastMessage.emit("Removed $removed near-duplicate lines")
        }
    }

    fun exportSplitSlice(uri: Uri, mode: ShardSplitMode, sliceKey: String) {
        viewModelScope.launch {
            try {
                val count = repository.exportSplitSliceToUri(uri, mode, sliceKey)
                _toastMessage.emit("Exported $count lines ($sliceKey)")
            } catch (e: Exception) {
                _toastMessage.emit("Split export failed: ${e.message ?: "Write error"}")
            }
        }
    }

    fun mergeSelectedShards(sourceShards: List<String>, targetShardName: String) {
        if (sourceShards.size < 2) {
            viewModelScope.launch { _toastMessage.emit("Select at least 2 shards to merge") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true) }
            try {
                val summary = repository.mergeShards(sourceShards, targetShardName, removeNearDupes = true)
                cachedBank = repository.getAllLines()
                updateFilteredBank()
                _uiState.update { it.copy(lastImportSummary = summary, isImporting = false) }
                refreshStorageHealth()
                _toastMessage.emit("Merged into \"${summary.shardName}\" (${summary.added} lines, ${summary.duplicatesSkipped} dupes cleaned)")
            } catch (e: Exception) {
                _uiState.update { it.copy(isImporting = false) }
                _toastMessage.emit("Merge failed: ${e.message ?: "Error"}")
            }
        }
    }

    // ── v6 One-Click Regression Tester ───────────────────────────────────────

    fun runRegressionSuite() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRunningRegression = true) }
            if (cachedBank.isEmpty()) {
                cachedBank = repository.getAllLines()
            }
            val memory = repository.getMemory()
            val report = RegressionTestRunner.runSuite(
                bank = cachedBank,
                memory = memory
            )
            _uiState.update { it.copy(lastRegressionReport = report, isRunningRegression = false) }
            _toastMessage.emit("Regression: ${report.passedCount}/${report.totalCases} passed · ${report.fallbackRatePct}% fallback")
        }
    }

    // ── v7 Chat Audit Suite, Bubble Feedback & Transcript Checker ───────────

    fun runChatAuditSuite() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRunningChatAudit = true) }
            if (cachedBank.isEmpty()) {
                cachedBank = repository.getAllLines()
            }
            val memory = repository.getMemory()
            val report = ChatAuditRunner.runAuditSuite(
                bank = cachedBank,
                memory = memory
            )
            _uiState.update { it.copy(lastChatAuditReport = report, isRunningChatAudit = false) }
            _toastMessage.emit(
                "Audit: ${report.passedScenarios}/${report.scenarioCount} scenarios passed · ${report.fallbackRatePct}% fallback"
            )
        }
    }

    fun setTranscriptAuditWindow(windowSize: Int) {
        val safe = windowSize.coerceIn(20, 50)
        _uiState.update { cur ->
            cur.copy(
                transcriptWindowSize = safe,
                transcriptAudit = TranscriptAuditAnalyzer.analyze(
                    messages = cur.messages,
                    windowSize = safe,
                    queuedReviewCount = cur.unmatchedPhrases.size
                )
            )
        }
    }

    fun toggleBubbleFeedback(messageId: Long, selected: BubbleFeedback) {
        viewModelScope.launch {
            val msgs = _uiState.value.messages
            val index = msgs.indexOfFirst { it.id == messageId }
            if (index < 0) return@launch
            val msg = msgs[index]
            val next = if (msg.feedbackStatus == selected) null else selected
            val prevUser = msgs.take(index).lastOrNull { it.sender == MessageSender.USER }?.text
            val tod = _uiState.value.effectiveTimeOfDay

            repository.setMessageFeedback(
                messageId = messageId,
                feedback = next,
                botText = msg.text,
                precedingUserText = prevUser,
                timeOfDay = tod
            )
            when (next) {
                BubbleFeedback.GOOD -> _toastMessage.emit("Marked reply as Good")
                BubbleFeedback.OFF_TONE -> _toastMessage.emit("Queued Off-Tone reply in Unmatched / Review Vault")
                null -> Unit
            }
        }
    }

    // ── v6 Privacy-Safe Backup & Reset ───────────────────────────────────────

    fun exportPrivacyBackup(uri: Uri) {
        viewModelScope.launch {
            try {
                val unmatchedCount = repository.exportPrivacyBackupToUri(uri)
                _toastMessage.emit("Backup saved (prefs + memory + $unmatchedCount vault items)")
            } catch (e: Exception) {
                _toastMessage.emit("Backup failed: ${e.message ?: "Write error"}")
            }
        }
    }

    fun importPrivacyBackup(uri: Uri) {
        viewModelScope.launch {
            try {
                val summary = repository.importPrivacyBackupFromUri(uri)
                refreshStorageHealth()
                val note = if (summary.warnings.isNotEmpty()) " (${summary.warnings.size} note)" else ""
                _toastMessage.emit("Backup restored · ${summary.unmatchedImported} vault items$note")
            } catch (e: Exception) {
                _toastMessage.emit("Restore failed: ${e.message ?: "Invalid backup JSON"}")
            }
        }
    }

    fun wipeLocalDataKeepingIdentity() {
        replyJob?.cancel()
        pendingTexts.clear()
        pendingMessageIds.clear()
        activeTurnToken++
        viewModelScope.launch {
            repository.wipeLocalDataKeepingIdentity()
            cachedBank = repository.getAllLines()
            updateFilteredBank()
            _uiState.update {
                it.copy(
                    draftText = "",
                    presenceStage = PresenceStage.ONLINE,
                    queuedPendingCount = 0,
                    pendingMemoryHint = null,
                    lastAuditReport = null,
                    lastRegressionReport = null,
                    lastChatAuditReport = null,
                    lastDebugTrace = null,
                    lastImportSummary = null,
                    expandedOlderCount = 0
                )
            }
            refreshStorageHealth()
            _toastMessage.emit("Local data wiped — locked Hoor identity & core bank kept intact")
        }
    }

    // ── v9 Welcome / Terms & Privacy Acceptance Gate ─────────────────────────

    fun acceptTermsAndEnterChat(startCoachMode: Boolean) {
        viewModelScope.launch {
            val current = repository.getSettings()
            val lessons = _uiState.value.coachLessons.ifEmpty { CoachLessonBank.loadFromAssets(getApplication()) }
            if (_uiState.value.coachLessons.isEmpty()) {
                _uiState.update { it.copy(coachLessons = lessons) }
            }
            val shouldStartCoach = startCoachMode
            repository.saveSettings(
                current.copy(
                    termsAccepted = true,
                    coachModeEnabled = shouldStartCoach,
                    coachRetryTarget = if (shouldStartCoach) "" else current.coachRetryTarget,
                    activeScenario = if (shouldStartCoach) null else current.activeScenario
                )
            )
            if (shouldStartCoach && !current.coachModeEnabled) {
                val activeLesson = EnglishCoachEngine.getCurrentLesson(lessons, current.coachLevel, current.coachLessonIndex)
                repository.insertMessage(
                    ChatMessage(
                        text = "Gentle English Coach is on (${current.coachLevel.shortLabel}). ${activeLesson.promptEn}\nHint: ${activeLesson.romanUrduHint}",
                        sender = MessageSender.BOT,
                        timestamp = System.currentTimeMillis(),
                        moodTag = "Coach",
                        scenarioTag = "Coach · ${current.coachLevel.shortLabel}",
                        sourceShard = "gentle_english_coach_v1"
                    )
                )
                _toastMessage.emit("Gentle Coach ready · Say \"skip\" anytime for normal chat")
            }
        }
    }

    // ── v6 Low-End Performance Guard ─────────────────────────────────────────

    fun setRenderedBubbleCap(cap: Int) {
        val safe = cap.coerceIn(30, 300)
        _uiState.update { it.copy(renderedBubbleCap = safe, expandedOlderCount = 0) }
        refreshStorageHealth()
    }

    fun loadOlderMessagesBatch() {
        _uiState.update { it.copy(expandedOlderCount = it.expandedOlderCount + 60) }
    }

    fun archiveOlderMessages(keepLatest: Int = 100) {
        viewModelScope.launch {
            val pruned = repository.archiveOldMessages(keepLatest)
            _uiState.update { it.copy(expandedOlderCount = 0) }
            refreshStorageHealth()
            _toastMessage.emit(
                if (pruned > 0) "Archived $pruned older bubbles (kept latest $keepLatest)"
                else "Chat is already compact ($keepLatest bubble limit)"
            )
        }
    }

    fun refreshStorageHealth() {
        viewModelScope.launch {
            val health = repository.computeStorageHealth(
                renderedCap = _uiState.value.renderedBubbleCap,
                activeTimers = if (replyJob?.isActive == true) 1 else 0
            )
            _uiState.update { it.copy(storageHealth = health) }
        }
    }

    private fun updateFilteredBank() {
        val state = _uiState.value
        val query = state.bankSearchQuery.trim().lowercase()
        val cat = state.selectedBankCategory
        val filtered = cachedBank.asSequence()
            .filter { cat == "all" || it.category == cat }
            .filter {
                query.isEmpty() ||
                    it.text.lowercase().contains(query) ||
                    it.keywords.lowercase().contains(query) ||
                    it.shardName.lowercase().contains(query)
            }
            .take(120)
            .toList()
        _uiState.update { it.copy(bankPreviewLines = filtered) }
    }

    private fun resolveFileName(uri: Uri): String? {
        val cursor = getApplication<Application>().contentResolver.query(
            uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
        ) ?: return null
        return cursor.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }
}
