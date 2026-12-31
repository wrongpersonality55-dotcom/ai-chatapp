package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BondLevel
import com.example.data.model.BubbleFeedback
import com.example.data.model.ChatAppearance
import com.example.data.model.CoachLevel
import com.example.data.model.PresenceStage
import com.example.data.model.TimeOfDay
import com.example.engine.EnglishCoachEngine
import com.example.ui.components.ActiveScenarioBanner
import com.example.ui.components.ChatAppearanceSheet
import com.example.ui.components.ChatMessageItem
import com.example.ui.components.ChatWallpaperBackdrop
import com.example.ui.components.StagedPresenceBubble
import com.example.ui.components.TimeBadgePill
import com.example.ui.components.TranscriptAuditBottomSheet
import com.example.ui.components.rememberCompanionAvatarModel
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.LocalChatBubblePalette
import com.example.ui.theme.OnlineGreen
import com.example.ui.viewmodel.EmberUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    state: EmberUiState,
    onDraftChange: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onExitScenario: () -> Unit,
    onSkipIcebreaker: () -> Unit,
    onToggleCoachMode: () -> Unit,
    onSelectCoachLevel: (CoachLevel) -> Unit,
    onNextCoachLesson: () -> Unit,
    onSkipCoach: () -> Unit,
    onSetTimeOverride: (TimeOfDay) -> Unit,
    onApplyMemoryHint: () -> Unit,
    onDismissMemoryHint: () -> Unit,
    onClearChat: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenFlows: () -> Unit,
    onUpdateAppearance: (ChatAppearance) -> Unit,
    onPickCustomAvatar: (Uri) -> Unit,
    onResetCustomAvatar: () -> Unit,
    onPickCustomWallpaper: (Uri) -> Unit,
    onResetCustomWallpaper: () -> Unit,
    onSaveDisplayName: (String, String) -> Unit,
    onLoadOlderMessages: () -> Unit,
    onBubbleFeedback: (Long, BubbleFeedback) -> Unit,
    onSelectTranscriptWindow: (Int) -> Unit,
    onOpenAboutHelp: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showQuickEmoji by rememberSaveable { mutableStateOf(false) }
    var showClearDialog by rememberSaveable { mutableStateOf(false) }
    var showTimeSheet by rememberSaveable { mutableStateOf(false) }
    var showAppearanceSheet by rememberSaveable { mutableStateOf(false) }
    var showAuditSheet by rememberSaveable { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var highlightedMessageId by remember { mutableStateOf<Long?>(null) }

    val palette = LocalChatBubblePalette.current
    val avatarModel = rememberCompanionAvatarModel(state.settings.appearance)
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val draft = state.draftText

    val visibleLimit = state.renderedBubbleCap + state.expandedOlderCount
    val hiddenOlderCount = (state.messages.size - visibleLimit).coerceAtLeast(0)
    val visibleMessages = remember(state.messages, visibleLimit) {
        if (state.messages.size > visibleLimit) state.messages.takeLast(visibleLimit)
        else state.messages
    }

    LaunchedEffect(visibleMessages.size, state.presenceStage) {
        val total = visibleMessages.size + if (state.presenceStage != PresenceStage.ONLINE) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    val quickEmojis = listOf("😊", "😂", "😢", "😡", "😴", "🧡", "😏", "🎉", "🌙", "☕", "🥺", "🔥")
    val pendingIcebreaker = if (state.settings.activeScenario == null && !state.settings.coachModeEnabled && !state.settings.icebreakerDismissed) {
        state.settings.pendingIcebreaker
    } else null
    val coachActive = state.settings.coachModeEnabled && state.settings.activeScenario == null
    val currentCoachLesson = remember(coachActive, state.coachLessons, state.settings.coachLevel, state.settings.coachLessonIndex) {
        if (coachActive) {
            EnglishCoachEngine.getCurrentLesson(
                lessons = state.coachLessons,
                level = state.settings.coachLevel,
                index = state.settings.coachLessonIndex
            )
        } else null
    }
    var showCoachLevels by rememberSaveable { mutableStateOf(false) }

    val quickFollowUps = remember(state.settings.activeScenario, state.effectiveTimeOfDay, pendingIcebreaker, coachActive) {
        if (state.settings.activeScenario != null) {
            listOf("Honestly...", "Tell me more", "Stop thread")
        } else if (coachActive) {
            listOf("Chalo chai peete hain", "I am feeling bore", "I didn't went", "Normal chat")
        } else if (pendingIcebreaker != null) {
            listOf("Who are you?", "What do you do?", "Skip intro", "Salam!")
        } else if (state.effectiveTimeOfDay == TimeOfDay.LATE_NIGHT) {
            listOf("Neend nahi aa rahi", "Ibn Sina?", "Rain walk", "Why?", "🌙")
        } else {
            listOf("Salam!", "Need courage", "Nietzsche?", "Bazaar & chai", "Vent", "Rough day")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // WhatsApp-style Companion Top Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Avatar with online indicator dot (in-chat DP only; app icon stays locked)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clickable { showAppearanceSheet = true }
                ) {
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_hoor_avatar)
                    } else null
                    AsyncImage(
                        model = avatarModel,
                        contentDescription = stringResource(R.string.cd_companion_avatar),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(palette.glowSurface)
                    )
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(
                                if (state.presenceStage == PresenceStage.ONLINE) OnlineGreen else palette.accent
                            )
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.companion_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Surface(
                            color = palette.accent.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "OFFLINE v7",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentSoft,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }

                    val bond = BondLevel.fromPoints(state.settings.bondPoints)
                    val statusLine = when {
                        state.queuedPendingCount > 1 && state.presenceStage != PresenceStage.ONLINE ->
                            "${state.presenceStage.statusText} (${state.queuedPendingCount} merged)"
                        state.presenceStage != PresenceStage.ONLINE -> state.presenceStage.statusText
                        else -> buildString {
                            append("Online · ${state.effectiveTimeOfDay.label} · ${state.settings.delaySpeed.label}")
                            if (state.settings.showBondMeter) append(" · Lv ${bond.level}")
                            if (state.settings.dailyStreak >= 2) append(" · ${state.settings.dailyStreak}d🔥")
                        }
                    }
                    Text(
                        text = statusLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.presenceStage != PresenceStage.ONLINE) palette.accentSoft
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                TimeBadgePill(
                    label = if (state.settings.timeOverride == TimeOfDay.AUTO) {
                        "Auto·${state.effectiveTimeOfDay.shortLabel}"
                    } else {
                        state.settings.timeOverride.shortLabel
                    },
                    isOverride = state.settings.timeOverride != TimeOfDay.AUTO,
                    onClick = { showTimeSheet = true }
                )

                IconButton(
                    onClick = { showAppearanceSheet = true },
                    modifier = Modifier.testTag("chat_appearance_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = stringResource(R.string.cd_chat_appearance),
                        tint = palette.accentSoft,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.testTag("chat_more_button")
                    ) {
                        Icon(
                            imageVector = if (state.settings.darkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = stringResource(R.string.cd_more_options),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("In-Chat Appearance & DP") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = null,
                                    tint = palette.accentSoft
                                )
                            },
                            onClick = {
                                showMenu = false
                                showAppearanceSheet = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (state.settings.darkTheme) "Switch to Light Theme" else "Switch to Dark Theme") },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (state.settings.darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                showMenu = false
                                onToggleTheme()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Transcript Audit (20–50)") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Assessment,
                                    contentDescription = null,
                                    tint = palette.accentSoft
                                )
                            },
                            onClick = {
                                showMenu = false
                                showAuditSheet = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Start Mini Scenario") },
                            onClick = {
                                showMenu = false
                                onOpenFlows()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_about_help)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = palette.accentSoft
                                )
                            },
                            onClick = {
                                showMenu = false
                                onOpenAboutHelp()
                            },
                            modifier = Modifier.testTag("menu_about_help_item")
                        )
                        DropdownMenuItem(
                            text = { Text("Clear conversation") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                showMenu = false
                                showClearDialog = true
                            }
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), thickness = 0.6.dp)

        // Wallpaper + Message area
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            ChatWallpaperBackdrop(
                appearance = state.settings.appearance,
                darkTheme = state.settings.darkTheme,
                modifier = Modifier.fillMaxSize()
            )

            Column(modifier = Modifier.fillMaxSize()) {
                // Active scenario progress banner
                val activeScenario = state.settings.activeScenario
                if (activeScenario != null) {
                    ActiveScenarioBanner(
                        active = activeScenario,
                        onExit = onExitScenario,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                // v7.2 Gentle Spoken English Coach banner (collapsible levels, always skippable)
                AnimatedVisibility(visible = coachActive && currentCoachLesson != null) {
                    if (coachActive && currentCoachLesson != null) {
                        val level = state.settings.coachLevel
                        val levelTotal = state.coachLessons.count { it.level == level }.coerceAtLeast(1)
                        val displayIdx = (state.settings.coachLessonIndex % levelTotal) + 1
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .testTag("coach_lesson_banner")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            onClick = { showCoachLevels = !showCoachLevels },
                                            color = palette.accent.copy(alpha = 0.22f),
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Text(
                                                text = "COACH · ${level.shortLabel} $displayIdx/$levelTotal ▾",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.accentSoft,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                            )
                                        }
                                        if (state.settings.coachRetryTarget.isNotBlank()) {
                                            Text(
                                                text = "Retry ready",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = OnlineGreen,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(
                                            onClick = onNextCoachLesson,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("coach_next_lesson_button")
                                        ) {
                                            Text("Next", color = palette.accentSoft, fontWeight = FontWeight.SemiBold)
                                        }
                                        TextButton(
                                            onClick = onSkipCoach,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("coach_skip_button")
                                        ) {
                                            Text("Skip", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                Text(
                                    text = currentCoachLesson.promptEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (currentCoachLesson.romanUrduHint.isNotBlank()) {
                                    Text(
                                        text = "Hint: ${currentCoachLesson.romanUrduHint}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                AnimatedVisibility(visible = showCoachLevels) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(top = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CoachLevel.entries.forEach { lv ->
                                            val selected = lv == level
                                            Surface(
                                                onClick = {
                                                    onSelectCoachLevel(lv)
                                                    showCoachLevels = false
                                                },
                                                color = if (selected) palette.accent.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainer,
                                                border = BorderStroke(
                                                    0.8.dp,
                                                    if (selected) palette.accent else MaterialTheme.colorScheme.outline
                                                ),
                                                shape = RoundedCornerShape(999.dp),
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Text(
                                                    text = "${lv.order}. ${lv.shortLabel}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (selected) palette.accentSoft else MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // v7 Guided First-Contact Icebreaker prompt (always skippable, non-blocking)
                AnimatedVisibility(visible = pendingIcebreaker != null) {
                    if (pendingIcebreaker != null) {
                        val filledCore = state.memory.coreProfileFilledCount
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.48f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .testTag("icebreaker_prompt_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            color = palette.accent.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "INTRO · ${filledCore.coerceAtMost(6)}/6",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.accentSoft,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = pendingIcebreaker.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = pendingIcebreaker.questionEn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = onSkipIcebreaker,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("skip_icebreaker_button")
                                ) {
                                    Text(
                                        text = "Skip",
                                        color = palette.accentSoft,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Passive safe memory save hint chip
                val hint = state.pendingMemoryHint
                AnimatedVisibility(visible = hint != null) {
                    if (hint != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BookmarkAdd,
                                    contentDescription = null,
                                    tint = palette.accentSoft,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = hint.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = onApplyMemoryHint,
                                    modifier = Modifier.testTag("accept_memory_hint_button")
                                ) {
                                    Text("Save", color = palette.accentSoft, fontWeight = FontWeight.Bold)
                                }
                                IconButton(
                                    onClick = onDismissMemoryHint,
                                    modifier = Modifier.testTag("dismiss_memory_hint_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Dismiss memory suggestion",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Messages LazyColumn (windowed for low-end device smoothness)
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(top = 8.dp, bottom = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (hiddenOlderCount > 0) {
                        item(key = "load_older_messages") {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                            ) {
                                Surface(
                                    onClick = onLoadOlderMessages,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                                    border = BorderStroke(0.8.dp, palette.accent.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.testTag("load_older_messages_button")
                                ) {
                                    Text(
                                        text = "Load earlier messages ($hiddenOlderCount hidden)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.accentSoft,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                    items(visibleMessages, key = { it.id }) { msg ->
                        ChatMessageItem(
                            message = msg,
                            isHighlighted = highlightedMessageId == msg.id,
                            onQuoteClick = { targetId ->
                                val idx = visibleMessages.indexOfFirst { it.id == targetId }
                                if (idx >= 0) {
                                    val offset = if (hiddenOlderCount > 0) 1 else 0
                                    scope.launch {
                                        listState.animateScrollToItem(idx + offset)
                                        highlightedMessageId = targetId
                                        delay(1400L)
                                        if (highlightedMessageId == targetId) highlightedMessageId = null
                                    }
                                } else if (hiddenOlderCount > 0) {
                                    onLoadOlderMessages()
                                }
                            },
                            onFeedback = onBubbleFeedback
                        )
                    }
                    if (state.presenceStage != PresenceStage.ONLINE) {
                        item(key = "presence_indicator") {
                            StagedPresenceBubble(stage = state.presenceStage)
                        }
                    }
                }

                // Quick phrase & short follow-up pills + pinned Gentle Coach toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onToggleCoachMode,
                        color = if (coachActive) palette.accent.copy(alpha = 0.26f) else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                        border = BorderStroke(
                            0.9.dp,
                            if (coachActive) palette.accent else MaterialTheme.colorScheme.outline
                        ),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("toggle_coach_mode_chip")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = "Toggle Gentle English Coach",
                                tint = if (coachActive) palette.accentSoft else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (coachActive) "Coach On" else "Coach",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (coachActive) palette.accentSoft else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (coachActive) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }

                    quickFollowUps.forEach { chipText ->
                        Surface(
                            onClick = { onSendMessage(chipText) },
                            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = chipText,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // Optional quick emoji drawer
                AnimatedVisibility(visible = showQuickEmoji) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            quickEmojis.forEach { emoji ->
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .clickable { onDraftChange(draft + emoji) }
                                ) {
                                    Text(
                                        text = emoji,
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                }
                            }
                        }
                    }
                }

                // WhatsApp-style composer row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        ) {
                            IconButton(
                                onClick = { showQuickEmoji = !showQuickEmoji },
                                modifier = Modifier.testTag("emoji_toggle_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mood,
                                    contentDescription = stringResource(R.string.cd_emoji_drawer),
                                    tint = if (showQuickEmoji) palette.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            OutlinedTextField(
                                value = draft,
                                onValueChange = onDraftChange,
                                placeholder = {
                                    Text(
                                        text = if (state.effectiveTimeOfDay == TimeOfDay.LATE_NIGHT)
                                            "Quiet night message..."
                                        else "Message in English or Roman Urdu...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                maxLines = 4,
                                textStyle = MaterialTheme.typography.bodyLarge,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Send
                                ),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        if (draft.isNotBlank()) {
                                            onSendMessage(draft)
                                            showQuickEmoji = false
                                        }
                                    }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    cursorColor = palette.accent
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chat_message_input")
                            )
                        }
                    }

                    // Theme-harmonized send FAB
                    val canSend = draft.isNotBlank()
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(
                                if (canSend) Brush.linearGradient(listOf(palette.userBubbleStart, palette.userBubbleEnd))
                                else Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.surfaceContainerHigh,
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                )
                            )
                            .clickable(enabled = canSend) {
                                onSendMessage(draft)
                                showQuickEmoji = false
                            }
                            .testTag("send_message_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.cd_send_message),
                            tint = if (canSend) CrispWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear conversation?") },
            text = {
                Text("This clears chat messages and recent mood context. Your local memory slots and imported JSON shards stay safe.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearChat()
                    }
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showTimeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTimeSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Time-of-Day Tone Override",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Test how Hoor shifts tone for morning, afternoon, evening, or late-night check-ins.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))

                TimeOfDay.entries.forEach { period ->
                    val selected = state.settings.timeOverride == period
                    Surface(
                        onClick = {
                            onSetTimeOverride(period)
                            showTimeSheet = false
                        },
                        color = if (selected) palette.accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (selected) palette.accent else MaterialTheme.colorScheme.outline
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = period.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) palette.accentSoft else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when (period) {
                                        TimeOfDay.AUTO -> "Follows device clock (currently ${state.effectiveTimeOfDay.label})"
                                        TimeOfDay.MORNING -> "Fresh AM tone & chai/start-of-day nudges"
                                        TimeOfDay.AFTERNOON -> "Light midday check-ins & energy prompts"
                                        TimeOfDay.EVENING -> "Unwind tone & recap of the day"
                                        TimeOfDay.LATE_NIGHT -> "Quiet tone & soft sleep/rest check-ins"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    if (showAppearanceSheet) {
        ChatAppearanceSheet(
            appearance = state.settings.appearance,
            memory = state.memory,
            darkTheme = state.settings.darkTheme,
            onDismiss = { showAppearanceSheet = false },
            onUpdateAppearance = onUpdateAppearance,
            onPickCustomAvatar = onPickCustomAvatar,
            onResetCustomAvatar = onResetCustomAvatar,
            onPickCustomWallpaper = onPickCustomWallpaper,
            onResetCustomWallpaper = onResetCustomWallpaper,
            onSaveDisplayName = { newName, newNick ->
                onSaveDisplayName(newName, newNick)
            }
        )
    }

    if (showAuditSheet) {
        TranscriptAuditBottomSheet(
            summary = state.transcriptAudit,
            onSelectWindow = onSelectTranscriptWindow,
            onDismiss = { showAuditSheet = false }
        )
    }
}
