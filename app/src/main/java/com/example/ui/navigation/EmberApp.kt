package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.screens.BankScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.FlowsScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.WelcomeHomeScreen
import com.example.ui.theme.EmberChatTheme
import com.example.ui.theme.LocalChatBubblePalette
import com.example.ui.viewmodel.ChatViewModel

enum class EmberTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CHAT("chat", R.string.nav_chat, Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    FLOWS("flows", R.string.nav_flows, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    MEMORY("memory", R.string.nav_memory, Icons.Rounded.Memory, Icons.Outlined.Memory),
    BANK("bank", R.string.nav_bank, Icons.Rounded.Layers, Icons.Outlined.Layers)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmberApp(viewModel: ChatViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(EmberTab.CHAT) }
    var showAboutHelp by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back button returns cleanly from secondary tabs to Chat
    if (!showAboutHelp && currentTab != EmberTab.CHAT) {
        BackHandler { currentTab = EmberTab.CHAT }
    }

    EmberChatTheme(
        darkTheme = state.settings.darkTheme,
        chatBubbleTheme = state.settings.appearance.bubbleTheme
    ) {
        val palette = LocalChatBubblePalette.current

        if (!state.isReady) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            )
            return@EmberChatTheme
        }

        if (!state.settings.termsAccepted || showAboutHelp) {
            val isFirstRun = !state.settings.termsAccepted
            WelcomeHomeScreen(
                isFirstRunGate = isFirstRun,
                termsAlreadyAccepted = state.settings.termsAccepted,
                totalBankLines = state.totalLines,
                startInCoachDefault = state.settings.coachModeEnabled,
                onEnterChat = { startCoach ->
                    viewModel.acceptTermsAndEnterChat(startCoach)
                    showAboutHelp = false
                    currentTab = EmberTab.CHAT
                },
                onOpenBackupSettings = {
                    if (isFirstRun) {
                        viewModel.acceptTermsAndEnterChat(false)
                    }
                    showAboutHelp = false
                    currentTab = EmberTab.FLOWS
                },
                onWipeLocalData = {
                    viewModel.wipeLocalDataKeepingIdentity()
                    showAboutHelp = false
                },
                onBack = if (isFirstRun) null else ({ showAboutHelp = false })
            )
            return@EmberChatTheme
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp
            val imeVisible = WindowInsets.isImeVisible

            val content: @Composable (Modifier) -> Unit = { contentModifier ->
                when (currentTab) {
                    EmberTab.CHAT -> ChatScreen(
                        state = state,
                        onDraftChange = viewModel::updateDraft,
                        onSendMessage = viewModel::sendMessage,
                        onExitScenario = viewModel::exitActiveScenario,
                        onSkipIcebreaker = viewModel::skipIcebreaker,
                        onToggleCoachMode = viewModel::toggleCoachMode,
                        onSelectCoachLevel = viewModel::selectCoachLevel,
                        onNextCoachLesson = viewModel::nextCoachLesson,
                        onSkipCoach = viewModel::skipCoachToNormalChat,
                        onSetTimeOverride = viewModel::setTimeOverride,
                        onApplyMemoryHint = viewModel::applyMemoryHint,
                        onDismissMemoryHint = viewModel::dismissMemoryHint,
                        onClearChat = viewModel::clearChat,
                        onToggleTheme = viewModel::toggleDarkTheme,
                        onOpenFlows = { currentTab = EmberTab.FLOWS },
                        onUpdateAppearance = viewModel::updateAppearance,
                        onPickCustomAvatar = viewModel::pickCustomAvatar,
                        onResetCustomAvatar = viewModel::resetCustomAvatar,
                        onPickCustomWallpaper = viewModel::pickCustomWallpaper,
                        onResetCustomWallpaper = viewModel::resetCustomWallpaper,
                        onSaveDisplayName = viewModel::saveUserDisplayName,
                        onLoadOlderMessages = viewModel::loadOlderMessagesBatch,
                        onBubbleFeedback = viewModel::toggleBubbleFeedback,
                        onSelectTranscriptWindow = viewModel::setTranscriptAuditWindow,
                        onOpenAboutHelp = { showAboutHelp = true },
                        modifier = contentModifier
                    )
                    EmberTab.FLOWS -> FlowsScreen(
                        state = state,
                        onStartScenario = { id ->
                            viewModel.startScenario(id)
                            currentTab = EmberTab.CHAT
                        },
                        onExitScenario = viewModel::exitActiveScenario,
                        onSetTimeOverride = viewModel::setTimeOverride,
                        onSetDelaySpeed = viewModel::setDelaySpeed,
                        onToggleShowBondMeter = viewModel::toggleShowBondMeter,
                        onResetBondLevel = viewModel::resetBondLevel,
                        onPreviewReturnCheckIn = {
                            viewModel.triggerReturnCheckInPreview()
                            currentTab = EmberTab.CHAT
                        },
                        onToggleCoachMode = viewModel::toggleCoachMode,
                        onSelectCoachLevel = viewModel::selectCoachLevel,
                        onOpenCoachInChat = {
                            if (!state.settings.coachModeEnabled) viewModel.toggleCoachMode()
                            currentTab = EmberTab.CHAT
                        },
                        onExportPrivacyBackup = viewModel::exportPrivacyBackup,
                        onImportPrivacyBackup = viewModel::importPrivacyBackup,
                        onWipeLocalData = viewModel::wipeLocalDataKeepingIdentity,
                        onSelectBubbleCap = viewModel::setRenderedBubbleCap,
                        onArchiveOlderMessages = { viewModel.archiveOlderMessages(100) },
                        onRefreshStorageHealth = viewModel::refreshStorageHealth,
                        modifier = contentModifier
                    )
                    EmberTab.MEMORY -> MemoryScreen(
                        memory = state.memory,
                        onSaveMemory = viewModel::saveMemory,
                        onForgetAllMemory = viewModel::forgetAllMemory,
                        onRestartIcebreaker = {
                            viewModel.restartIcebreaker()
                            currentTab = EmberTab.CHAT
                        },
                        modifier = contentModifier
                    )
                    EmberTab.BANK -> BankScreen(
                        state = state,
                        onImportUri = viewModel::importJsonFile,
                        onImportPastedJson = viewModel::importPastedJson,
                        onExportBank = viewModel::exportBank,
                        onExportUnmatchedVault = viewModel::exportUnmatchedVault,
                        onDeleteUnmatchedPhrase = viewModel::deleteUnmatchedPhrase,
                        onClearUnmatchedVault = viewModel::clearUnmatchedVault,
                        onDeleteShard = viewModel::deleteShard,
                        onResetHistory = viewModel::resetNoRepeatHistory,
                        onRunMatcherDebug = viewModel::runMatcherDebug,
                        onSearchChange = viewModel::onBankSearchChange,
                        onCategorySelect = viewModel::onBankCategorySelect,
                        onRunShardAudit = viewModel::runShardStudioAudit,
                        onRemoveNearDupes = viewModel::removeNearDuplicatesFromBank,
                        onExportSplitSlice = viewModel::exportSplitSlice,
                        onMergeShards = viewModel::mergeSelectedShards,
                        onRunRegressionSuite = viewModel::runRegressionSuite,
                        onRunChatAudit = viewModel::runChatAuditSuite,
                        onSelectTranscriptWindow = viewModel::setTranscriptAuditWindow,
                        modifier = contentModifier
                    )
                }
            }

            if (useRail) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        Spacer(modifier = Modifier.weight(0.2f))
                        EmberTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        hasActiveScenario = state.settings.activeScenario != null,
                                        memoryCount = state.memory.filledCount
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = palette.accentSoft,
                                    selectedTextColor = palette.accentSoft,
                                    indicatorColor = palette.accent.copy(alpha = 0.2f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), thickness = 0.6.dp)
                    Box(modifier = Modifier.weight(1f)) {
                        content(Modifier.fillMaxSize())
                        SnackbarHost(hostState = snackbarHostState)
                    }
                }
            } else {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        // Hide bottom nav when keyboard is open on Chat so it feels full-screen WhatsApp
                        if (!(currentTab == EmberTab.CHAT && imeVisible)) {
                            Column(
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.surface)
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                            ) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                                    thickness = 0.6.dp
                                )
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 0.dp,
                                    windowInsets = WindowInsets(0, 0, 0, 0)
                                ) {
                                    EmberTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                TabIconWithBadge(
                                                    tab = tab,
                                                    selected = selected,
                                                    hasActiveScenario = state.settings.activeScenario != null,
                                                    memoryCount = state.memory.filledCount
                                                )
                                            },
                                            label = { Text(stringResource(tab.labelRes)) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = palette.accentSoft,
                                                selectedTextColor = palette.accentSoft,
                                                indicatorColor = palette.accent.copy(alpha = 0.2f),
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            modifier = Modifier.testTag("nav_tab_${tab.route}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    content(Modifier.fillMaxSize().padding(innerPadding))
                }
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    tab: EmberTab,
    selected: Boolean,
    hasActiveScenario: Boolean,
    memoryCount: Int
) {
    val iconVector = if (selected) tab.selectedIcon else tab.unselectedIcon
    val palette = LocalChatBubblePalette.current
    when {
        tab == EmberTab.FLOWS && hasActiveScenario -> BadgedBox(
            badge = { Badge(containerColor = palette.accent) }
        ) {
            Icon(iconVector, contentDescription = stringResource(tab.labelRes))
        }
        tab == EmberTab.MEMORY && memoryCount > 0 -> BadgedBox(
            badge = {
                Badge(containerColor = palette.accent) {
                    Text(memoryCount.toString())
                }
            }
        ) {
            Icon(iconVector, contentDescription = stringResource(tab.labelRes))
        }
        else -> Icon(iconVector, contentDescription = stringResource(tab.labelRes))
    }
}
