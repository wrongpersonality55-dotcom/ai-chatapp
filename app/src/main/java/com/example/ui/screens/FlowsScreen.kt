package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BondLevel
import com.example.data.model.CoachLevel
import com.example.data.model.DelaySpeed
import com.example.data.model.ScenarioId
import com.example.data.model.TimeOfDay
import com.example.ui.components.MoodChip
import com.example.ui.components.PerformanceGuardCard
import com.example.ui.components.PrivacyBackupCard
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmberOrangeGlow
import com.example.ui.theme.EmberOrangeSoft
import com.example.ui.viewmodel.EmberUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlowsScreen(
    state: EmberUiState,
    onStartScenario: (ScenarioId) -> Unit,
    onExitScenario: () -> Unit,
    onSetTimeOverride: (TimeOfDay) -> Unit,
    onSetDelaySpeed: (DelaySpeed) -> Unit,
    onToggleShowBondMeter: () -> Unit,
    onResetBondLevel: () -> Unit,
    onPreviewReturnCheckIn: () -> Unit,
    onToggleCoachMode: () -> Unit,
    onSelectCoachLevel: (CoachLevel) -> Unit,
    onOpenCoachInChat: () -> Unit,
    onExportPrivacyBackup: (Uri) -> Unit,
    onImportPrivacyBackup: (Uri) -> Unit,
    onWipeLocalData: () -> Unit,
    onSelectBubbleCap: (Int) -> Unit,
    onArchiveOlderMessages: () -> Unit,
    onRefreshStorageHealth: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showResetBondDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onRefreshStorageHealth()
    }

    val bond = BondLevel.fromPoints(state.settings.bondPoints)
    val span = (bond.nextLevelPoints - bond.minPoints).coerceAtLeast(1)
    val bondProgress = ((state.settings.bondPoints - bond.minPoints).toFloat() / span.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        item {
            Column {
                Text(
                    text = "Flows & Context Lab",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Manage 3-turn scenarios, Bond/Vibe meter, daily return check-ins, and time-of-day tone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Bond / Vibe Level Meter + Daily Streak Card (NEW v3)
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.9.dp, EmberOrange.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = EmberOrangeSoft,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Bond / Vibe Level",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        MoodChip(
                            label = "Day ${state.settings.dailyStreak.coerceAtLeast(1)} streak",
                            highlighted = state.settings.dailyStreak >= 2
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    if (state.settings.showBondMeter) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = "Lv ${bond.level} · ${bond.title}",
                                style = MaterialTheme.typography.titleLarge,
                                color = EmberOrangeSoft
                            )
                            Text(
                                text = "${state.settings.bondPoints} / ${bond.nextLevelPoints} pts",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { bondProgress },
                            color = EmberOrange,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(99.dp))
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Higher levels softly warm up greeting, comfort, and goodbye tone.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Bond meter is currently hidden from the Chat header.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Show meter in Chat header",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = state.settings.showBondMeter,
                            onCheckedChange = { onToggleShowBondMeter() },
                            colors = SwitchDefaults.colors(checkedTrackColor = EmberOrange),
                            modifier = Modifier.testTag("toggle_bond_meter_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onPreviewReturnCheckIn,
                            border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("preview_return_checkin_button")
                        ) {
                            Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp), tint = EmberOrangeSoft)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test Check-In", color = EmberOrangeSoft, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showResetBondDialog = true },
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reset_bond_button")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp), tint = DangerRed)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset Vibe", color = DangerRed, maxLines = 1)
                        }
                    }
                }
            }
        }

        // v7.2 Love + Gentle Spoken English Coach Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.9.dp, EmberOrange.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                tint = EmberOrangeSoft,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Gentle English Coach",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Switch(
                            checked = state.settings.coachModeEnabled,
                            onCheckedChange = { onToggleCoachMode() },
                            colors = SwitchDefaults.colors(checkedTrackColor = EmberOrange),
                            modifier = Modifier.testTag("flows_coach_mode_switch")
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "100% offline spoken English lessons (${state.coachLessons.size} JSON shard prompts). Auto-pauses whenever you vent or feel upset, and never penalizes streak or bond.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CoachLevel.entries.forEach { level ->
                            val selected = state.settings.coachLevel == level
                            Surface(
                                onClick = { onSelectCoachLevel(level) },
                                color = if (selected) EmberOrange.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    0.9.dp,
                                    if (selected) EmberOrange else MaterialTheme.colorScheme.outline
                                ),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "${level.order}. ${level.shortLabel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) EmberOrangeSoft else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenCoachInChat,
                        border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_coach_in_chat_button")
                    ) {
                        Text(
                            text = if (state.settings.coachModeEnabled) "Continue Coach in Chat" else "Start Coach in Chat",
                            color = EmberOrangeSoft
                        )
                    }
                }
            }
        }

        // Live Mood & Follow-up Context Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Psychology,
                            contentDescription = null,
                            tint = EmberOrangeSoft,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Mood & Follow-Up Context",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Last 3 tracked moods · Return mood: ${state.settings.lastMood.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    if (state.settings.recentMoods.isEmpty()) {
                        MoodChip(label = "No moods tracked yet — send a chat!", highlighted = false)
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            state.settings.recentMoods.forEachIndexed { idx, mood ->
                                MoodChip(
                                    label = "#${idx + 1} ${mood.label}",
                                    highlighted = idx == state.settings.recentMoods.lastIndex
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    val heavyActive = state.settings.recentMoods.takeLast(2).any { it.isSensitiveLowMood }
                    Surface(
                        color = if (heavyActive) EmberOrangeGlow else MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mood,
                                contentDescription = null,
                                tint = if (heavyActive) EmberOrangeSoft else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (heavyActive) {
                                    "Consistency guard ACTIVE: holding back hyper/over-cheerful replies after recent low mood."
                                } else {
                                    "Fuzzy follow-ups ready: try \"q?\", \"kyu?\", \"achaa?\", \"sch?\", or \"rly?\" in chat."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (heavyActive) CrispWhite else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Time-of-Day Manual Override Toggle
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = EmberOrangeSoft,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Time-of-Day Tone",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        MoodChip(
                            label = "Active: ${state.effectiveTimeOfDay.label}",
                            highlighted = state.settings.timeOverride != TimeOfDay.AUTO
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Override the clock for testing morning, afternoon, evening, or late-night check-ins.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TimeOfDay.entries.forEach { period ->
                            val selected = state.settings.timeOverride == period
                            Surface(
                                onClick = { onSetTimeOverride(period) },
                                color = if (selected) EmberOrange else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (selected) EmberOrange else MaterialTheme.colorScheme.outline
                                ),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.testTag("tod_chip_${period.key}")
                            ) {
                                Text(
                                    text = period.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) CrispWhite else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = EmberOrangeSoft,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Pace Mode & Receipt Realism",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${state.settings.delaySpeed.subtitle} · Sent ✓ → Delivered ✓✓ → Read ✓✓",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DelaySpeed.entries.forEach { speed ->
                            val selected = state.settings.delaySpeed == speed
                            Surface(
                                onClick = { onSetDelaySpeed(speed) },
                                color = if (selected) EmberOrange.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) EmberOrange else MaterialTheme.colorScheme.outline
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pace_mode_${speed.name}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                                ) {
                                    Text(
                                        text = speed.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) EmberOrangeSoft else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section header for mini scenarios
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = EmberOrangeSoft,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Mini Conversation Scenarios (3 Turns)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        items(ScenarioId.entries) { scenario ->
            val isActive = state.settings.activeScenario?.scenarioId == scenario
            val icon = when (scenario) {
                ScenarioId.LATE_NIGHT_CHECKIN -> Icons.Rounded.Bedtime
                ScenarioId.MISSING_EACH_OTHER -> Icons.Rounded.Favorite
                ScenarioId.PLAYFUL_TEASING -> Icons.Rounded.TheaterComedy
                ScenarioId.APOLOGY_MAKEUP -> Icons.Rounded.Handshake
            }
            Surface(
                color = if (isActive) EmberOrangeGlow.copy(alpha = 0.8f) else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (isActive) EmberOrange else MaterialTheme.colorScheme.outline
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(EmberOrange.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = EmberOrangeSoft,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = scenario.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = CrispWhite
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = scenario.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isActive) {
                            Spacer(modifier = Modifier.height(4.dp))
                            val activeTurn = state.settings.activeScenario?.turn ?: 1
                            Text(
                                text = "Active · Turn $activeTurn/${scenario.totalTurns}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmberOrangeSoft
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (isActive) {
                        OutlinedButton(
                            onClick = onExitScenario,
                            border = BorderStroke(1.dp, EmberOrange),
                            modifier = Modifier.testTag("stop_scenario_${scenario.name}")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Exit")
                        }
                    } else {
                        Button(
                            onClick = { onStartScenario(scenario) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmberOrange,
                                contentColor = CrispWhite
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("start_scenario_${scenario.name}")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("Start")
                        }
                    }
                }
            }
        }
        // Low-End Device Performance & Asset Readiness Guard (NEW v6)
        item {
            PerformanceGuardCard(
                health = state.storageHealth,
                renderedBubbleCap = state.renderedBubbleCap,
                onSelectCap = onSelectBubbleCap,
                onArchiveOlder = onArchiveOlderMessages,
                onRefresh = onRefreshStorageHealth
            )
        }

        // Privacy-Safe Backup & Clean Wipe (NEW v6)
        item {
            PrivacyBackupCard(
                onExportBackup = onExportPrivacyBackup,
                onImportBackup = onImportPrivacyBackup,
                onWipeAllData = onWipeLocalData
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showResetBondDialog) {
        AlertDialog(
            onDismissRequest = { showResetBondDialog = false },
            title = { Text("Reset Bond / Vibe level?") },
            text = { Text("This resets closeness points back to Level 1 (New Vibe). Your memory slots, streak, and imported shards stay intact.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetBondDialog = false
                        onResetBondLevel()
                    }
                ) {
                    Text("Reset", color = DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetBondDialog = false }) { Text("Cancel") }
            }
        )
    }
}
