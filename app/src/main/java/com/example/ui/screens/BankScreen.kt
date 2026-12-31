package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ShardSplitMode
import com.example.ui.components.ChatAuditSuiteCard
import com.example.ui.components.MoodChip
import com.example.ui.components.RegressionTesterCard
import com.example.ui.components.ShardStudioCard
import com.example.ui.components.TranscriptAuditCard
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmberOrangeGlow
import com.example.ui.theme.EmberOrangeSoft
import com.example.ui.viewmodel.EmberUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BankScreen(
    state: EmberUiState,
    onImportUri: (android.net.Uri) -> Unit,
    onImportPastedJson: (String, String) -> Unit,
    onExportBank: (android.net.Uri, Boolean) -> Unit,
    onExportUnmatchedVault: (android.net.Uri) -> Unit,
    onDeleteUnmatchedPhrase: (Long) -> Unit,
    onClearUnmatchedVault: () -> Unit,
    onDeleteShard: (String) -> Unit,
    onResetHistory: () -> Unit,
    onRunMatcherDebug: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onRunShardAudit: () -> Unit,
    onRemoveNearDupes: () -> Unit,
    onExportSplitSlice: (Uri, ShardSplitMode, String) -> Unit,
    onMergeShards: (List<String>, String) -> Unit,
    onRunRegressionSuite: () -> Unit,
    onRunChatAudit: () -> Unit,
    onSelectTranscriptWindow: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPasteDialog by rememberSaveable { mutableStateOf(false) }
    var showClearVaultDialog by rememberSaveable { mutableStateOf(false) }
    var pasteShardName by rememberSaveable { mutableStateOf("custom_shard_v6") }
    var pasteJsonText by rememberSaveable { mutableStateOf("") }
    var exportImportedOnly by rememberSaveable { mutableStateOf(false) }

    var showLineStudio by rememberSaveable { mutableStateOf(false) }
    var showUnmatchedVault by rememberSaveable { mutableStateOf(true) }
    var testPhrase by rememberSaveable { mutableStateOf("mis u bht") }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportUri(uri)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBank(uri, exportImportedOnly)
    }

    val exportVaultLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportUnmatchedVault(uri)
    }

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
                    text = "Reply Bank & Studio",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "6-scenario audit, transcript checker, Shard Studio & clean v7 bundles.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Capacity & No-Repeat History Window Hero Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.9.dp, EmberOrange.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${state.totalLines}",
                                style = MaterialTheme.typography.displaySmall,
                                color = EmberOrangeSoft
                            )
                            Text(
                                text = "Unique lines · ${state.shards.size} shard(s) · ${state.settings.duplicatesSkippedTotal} dupes cleaned",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (state.isImporting) {
                            CircularProgressIndicator(
                                color = EmberOrange,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(28.dp)
                            )
                        } else {
                            MoodChip(label = "5,000+ ready", highlighted = true)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    val bankProgress = (state.totalLines / 5000f).coerceIn(0.03f, 1f)
                    LinearProgressIndicator(
                        progress = { bankProgress },
                        color = EmberOrange,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(99.dp))
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = EmberOrangeSoft,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "No-Repeat Window: ${state.historyCount} / ${state.maxHistoryWindow}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Prevents repeating recent replies across shards",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = onResetHistory,
                                modifier = Modifier.testTag("reset_history_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = stringResource(R.string.cd_reset_history),
                                    tint = EmberOrangeSoft,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6-Scenario Multi-Turn Chat Audit Suite (NEW v7)
        item {
            ChatAuditSuiteCard(
                report = state.lastChatAuditReport,
                isRunning = state.isRunningChatAudit,
                onRunSuite = onRunChatAudit
            )
        }

        // 20-50 Message Transcript Checker (NEW v7)
        item {
            TranscriptAuditCard(
                summary = state.transcriptAudit,
                onSelectWindow = onSelectTranscriptWindow
            )
        }

        // Shard Studio (v6+)
        item {
            ShardStudioCard(
                shards = state.shards,
                categories = state.categories,
                languages = state.languages,
                auditReport = state.lastAuditReport,
                isAuditing = state.isAuditing,
                onRunAudit = onRunShardAudit,
                onRemoveNearDupes = onRemoveNearDupes,
                onExportSplitSlice = onExportSplitSlice,
                onMergeShards = onMergeShards
            )
        }

        // One-Click Regression & Scenario Tester (NEW v6)
        item {
            RegressionTesterCard(
                report = state.lastRegressionReport,
                isRunning = state.isRunningRegression,
                onRunSuite = onRunRegressionSuite
            )
        }

        // Unmatched Vault (v4+)
        item {
            val totalHits = state.unmatchedPhrases.sumOf { it.hitCount }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showUnmatchedVault = !showUnmatchedVault }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("toggle_unmatched_vault_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Inbox,
                                contentDescription = null,
                                tint = EmberOrangeSoft,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Unmatched / Review Vault (${state.unmatchedPhrases.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (totalHits > 0) "$totalHits logged fallback hits ready for new shards"
                                    else "Captures unmatched phrases automatically offline",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = if (showUnmatchedVault) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showUnmatchedVault) "Collapse Unmatched Vault" else "Expand Unmatched Vault",
                            tint = EmberOrangeSoft
                        )
                    }

                    AnimatedVisibility(visible = showUnmatchedVault) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                            if (state.unmatchedPhrases.isEmpty()) {
                                Text(
                                    text = "Clean match rate so far — any future phrase that hits fallback will appear here so you can write targeted lines.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { exportVaultLauncher.launch("hoor_unmatched_vault_v6.json") },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EmberOrange,
                                            contentColor = CrispWhite
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("export_unmatched_vault_button")
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Export Vault", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { showClearVaultDialog = true },
                                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.65f)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("clear_unmatched_vault_button")
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = DangerRed, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Clear Vault", color = DangerRed, maxLines = 1)
                                    }
                                }

                                state.unmatchedPhrases.take(15).forEach { entry ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = entry.phrase,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = "clean: \"${entry.cleaned.ifBlank { entry.normalized }}\" · ${entry.hitCount}× · ${entry.timeOfDay}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = EmberOrangeSoft,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (entry.phonetic.isNotBlank() || entry.topCandidates.isNotBlank()) {
                                                    val metaParts = buildList {
                                                        if (entry.phonetic.isNotBlank()) add("phon: \"${entry.phonetic}\"")
                                                        if (entry.topCandidates.isNotBlank()) add("top: ${entry.topCandidates}")
                                                    }
                                                    Text(
                                                        text = metaParts.joinToString(" · "),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            IconButton(onClick = { onDeleteUnmatchedPhrase(entry.id) }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Remove unmatched phrase",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Collapsible Built-In Line Studio / Matcher Debugger
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showLineStudio = !showLineStudio }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("toggle_line_studio_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.BugReport,
                                contentDescription = null,
                                tint = EmberOrangeSoft,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Line Studio / Matcher Debugger",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Language stats, duplicate count & live rule tester",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = if (showLineStudio) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showLineStudio) "Collapse Line Studio" else "Expand Line Studio",
                            tint = EmberOrangeSoft
                        )
                    }

                    AnimatedVisibility(visible = showLineStudio) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                            Text(
                                text = "Lines per Language",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                state.languages.forEach { lang ->
                                    MoodChip(
                                        label = "${lang.label}: ${lang.count}",
                                        highlighted = lang.language == "ur"
                                    )
                                }
                                MoodChip(
                                    label = "Dupes cleaned: ${state.settings.duplicatesSkippedTotal}",
                                    highlighted = state.settings.duplicatesSkippedTotal > 0
                                )
                            }

                            Text(
                                text = "Lines per Mood (Top Breakdown)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                state.categories.forEach { cat ->
                                    Surface(
                                        color = if (cat.isV2New) EmberOrangeGlow.copy(alpha = 0.6f)
                                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "${cat.label} · ${cat.count}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (cat.isV2New) EmberOrangeSoft else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                            Text(
                                text = "Test Phrase Matcher (Dry-Run)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = testPhrase,
                                    onValueChange = { testPhrase = it },
                                    placeholder = { Text("Try: mis u bht, achaa q?, angery") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = EmberOrange,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                        cursorColor = EmberOrange
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("debugger_phrase_input")
                                )
                                Button(
                                    onClick = { onRunMatcherDebug(testPhrase) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmberOrange,
                                        contentColor = CrispWhite
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                                    modifier = Modifier.testTag("run_matcher_debug_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Test phrase", modifier = Modifier.size(20.dp))
                                }
                            }

                            val trace = state.lastDebugTrace
                            if (trace != null) {
                                Surface(
                                    color = EmberOrangeGlow.copy(alpha = 0.72f),
                                    border = BorderStroke(0.8.dp, EmberOrange.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("matcher_debug_output")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = "${trace.ruleType} · Score ${trace.matchScore}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = EmberOrangeSoft
                                        )
                                        Text(
                                            text = "Cleaned: \"${trace.normalizedInput}\"",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CrispWhite
                                        )
                                        if (trace.phoneticInput.isNotBlank()) {
                                            Text(
                                                text = "Phonetic: \"${trace.phoneticInput}\" · Vocab: ${trace.dynamicVocabSize}${if (trace.negationDetected) " · NEGATED" else ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CrispWhite.copy(alpha = 0.85f)
                                            )
                                        }
                                        if (trace.variantExpansions.isNotEmpty()) {
                                            Text(
                                                text = "Variants: ${trace.variantExpansions.joinToString(", ")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmberOrangeSoft
                                            )
                                        }
                                        if (trace.topCandidatesSummary.isNotEmpty()) {
                                            Text(
                                                text = "Candidates: ${trace.topCandidatesSummary.joinToString(" · ")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmberOrangeSoft
                                            )
                                        }
                                        Text(
                                            text = "Mood: ${trace.matchedMood.label} → Bucket: ${trace.selectedCategory.label} · Pool: ${trace.candidatePoolSize}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CrispWhite
                                        )
                                        if (trace.fuzzyHits.isNotEmpty()) {
                                            Text(
                                                text = "Fuzzy hits: ${trace.fuzzyHits.joinToString(", ")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmberOrangeSoft
                                            )
                                        }
                                        HorizontalDivider(color = EmberOrange.copy(alpha = 0.25f))
                                        Text(
                                            text = "Match (${trace.winningShard}): ${trace.winningLine}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CrispWhite
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Data Hygiene Import Summary Banner (with broken entry sample preview!)
        val summary = state.lastImportSummary
        if (summary != null) {
            item {
                Surface(
                    color = EmberOrangeGlow,
                    border = BorderStroke(1.dp, EmberOrange),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Data Hygiene Report · \"${summary.shardName}\"",
                            style = MaterialTheme.typography.titleSmall,
                            color = CrispWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "+${summary.added} added · ${summary.duplicatesSkipped} dupes removed · ${summary.invalidSkipped} invalid skipped · Bank total: ${summary.totalInBankAfter}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmberOrangeSoft
                        )
                        if (summary.brokenSamples.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Skipped samples: ${summary.brokenSamples.joinToString(" | ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CrispWhite.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }

        // Import & Clean Backup Bundle Export Controls
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmberOrange,
                                contentColor = CrispWhite
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("import_json_file_button")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import JSON", maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = { showPasteDialog = true },
                            border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("paste_json_button")
                        ) {
                            Icon(Icons.Rounded.Code, contentDescription = null, tint = EmberOrangeSoft, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Paste JSON", color = EmberOrangeSoft, maxLines = 1)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                exportImportedOnly = false
                                exportLauncher.launch("hoor_clean_bundle_v6.json")
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_full_bank_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Clean Bundle", maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                exportImportedOnly = true
                                exportLauncher.launch("hoor_shards_backup.json")
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_shards_only_button")
                        ) {
                            Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Shards Only", maxLines = 1)
                        }
                    }

                    Text(
                        text = "Validates broken/blank/overlong entries on import, deduplicates automatically, and exports clean v6 JSON bundles.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Loaded Shards
        item {
            Text(
                text = "Loaded Shards",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(state.shards, key = { it.shardName }) { shard ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = null,
                        tint = if (shard.isBuiltin) MaterialTheme.colorScheme.onSurfaceVariant else EmberOrangeSoft,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = shard.shardName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${shard.count} lines · ${if (shard.isBuiltin) "Built-in Core" else "Imported Shard"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!shard.isBuiltin) {
                        IconButton(
                            onClick = { onDeleteShard(shard.shardName) },
                            modifier = Modifier.testTag("delete_shard_${shard.shardName}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete_shard),
                                tint = DangerRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        Box(modifier = Modifier.padding(end = 8.dp)) {
                            MoodChip(label = "CORE")
                        }
                    }
                }
            }
        }

        // Category Filter Pills + Search
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Browse Lines by Category",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = state.bankSearchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search text, keyword, or shard...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = EmberOrangeSoft) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmberOrange,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        cursorColor = EmberOrange
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryFilterChip(
                        label = "All (${state.totalLines})",
                        selected = state.selectedBankCategory == "all",
                        isV2 = false,
                        onClick = { onCategorySelect("all") }
                    )
                    state.categories.forEach { cat ->
                        CategoryFilterChip(
                            label = "${cat.label} (${cat.count})",
                            selected = state.selectedBankCategory == cat.category,
                            isV2 = cat.isV2New,
                            onClick = { onCategorySelect(cat.category) }
                        )
                    }
                }
            }
        }

        items(state.bankPreviewLines, key = { "${it.id}_${it.normalizedHash}" }) { line ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = line.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MoodChip(label = line.category, highlighted = !line.isBuiltin)
                        MoodChip(label = line.language)
                        if (line.timeOfDay != "any") {
                            MoodChip(label = line.timeOfDay)
                        }
                        Text(
                            text = line.shardName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }

    if (showPasteDialog) {
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text("Paste JSON Shard") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pasteShardName,
                        onValueChange = { pasteShardName = it },
                        label = { Text("Shard name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pasteJsonText,
                        onValueChange = { pasteJsonText = it },
                        label = { Text("JSON payload") },
                        placeholder = { Text("{\"comfort\": [\"Take a breath || I'm right here.\"]}") },
                        minLines = 5,
                        maxLines = 8,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("paste_json_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (pasteJsonText.isNotBlank()) {
                            onImportPastedJson(pasteJsonText, pasteShardName)
                            pasteJsonText = ""
                            showPasteDialog = false
                        }
                    }
                ) {
                    Text("Merge Shard", color = EmberOrangeSoft, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearVaultDialog) {
        AlertDialog(
            onDismissRequest = { showClearVaultDialog = false },
            title = { Text("Clear Unmatched Vault?") },
            text = { Text("This clears logged unmatched user phrases. Your reply bank and imported shards remain untouched.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearVaultDialog = false
                        onClearUnmatchedVault()
                    }
                ) {
                    Text("Clear Vault", color = DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearVaultDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CategoryFilterChip(
    label: String,
    selected: Boolean,
    isV2: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = when {
            selected -> EmberOrange
            isV2 -> EmberOrangeGlow.copy(alpha = 0.7f)
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
            0.8.dp,
            when {
                selected -> EmberOrange
                isV2 -> EmberOrange.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.outline
            }
        ),
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isV2 && !selected) {
                Text(
                    text = "v2",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmberOrangeSoft
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) CrispWhite else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
