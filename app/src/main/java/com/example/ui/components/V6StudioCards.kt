package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryCount
import com.example.data.model.LanguageCount
import com.example.data.model.RegressionSuiteReport
import com.example.data.model.ShardSplitMode
import com.example.data.model.ShardStudioAuditReport
import com.example.data.model.ShardSummary
import com.example.data.model.StorageHealthReport
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.LocalChatBubblePalette
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.WarningAmber

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> "%.2f MB".format(bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> "%.1f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShardStudioCard(
    shards: List<ShardSummary>,
    categories: List<CategoryCount>,
    languages: List<LanguageCount>,
    auditReport: ShardStudioAuditReport?,
    isAuditing: Boolean,
    onRunAudit: () -> Unit,
    onRemoveNearDupes: () -> Unit,
    onExportSplitSlice: (Uri, ShardSplitMode, String) -> Unit,
    onMergeShards: (List<String>, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalChatBubblePalette.current
    var expanded by rememberSaveable { mutableStateOf(true) }
    var splitMode by rememberSaveable { mutableStateOf(ShardSplitMode.BY_MOOD) }
    var pendingSplitKey by remember { mutableStateOf<String?>(null) }
    var showMergeDialog by rememberSaveable { mutableStateOf(false) }

    val splitExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val key = pendingSplitKey
        if (uri != null && key != null) {
            onExportSplitSlice(uri, splitMode, key)
        }
        pendingSplitKey = null
    }

    val sliceKeys = remember(splitMode, categories, languages, shards) {
        when (splitMode) {
            ShardSplitMode.BY_MOOD -> categories.map { it.label to it.count }
            ShardSplitMode.BY_LANGUAGE -> languages.map { it.label to it.count }
            ShardSplitMode.BY_SHARD -> shards.map { it.shardName to it.count }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("toggle_shard_studio_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        tint = palette.accentSoft,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Shard Studio (v6)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Split, merge, dedupe near-duplicates & flag broken lines",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse Shard Studio" else "Expand Shard Studio",
                    tint = palette.accentSoft
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onRunAudit,
                            enabled = !isAuditing,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = CrispWhite
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("run_shard_audit_button")
                        ) {
                            if (isAuditing) {
                                CircularProgressIndicator(
                                    color = CrispWhite,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Audit & Dedupe", maxLines = 1)
                        }

                        val importedCount = shards.count { !it.isBuiltin }
                        OutlinedButton(
                            onClick = { showMergeDialog = true },
                            enabled = importedCount >= 2,
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = if (importedCount >= 2) 0.7f else 0.25f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_merge_shards_button")
                        ) {
                            Icon(Icons.Rounded.MergeType, contentDescription = null, tint = palette.accentSoft, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Merge ($importedCount)", color = palette.accentSoft, maxLines = 1)
                        }
                    }

                    if (auditReport != null) {
                        Surface(
                            color = palette.glowSurface.copy(alpha = 0.7f),
                            border = BorderStroke(0.8.dp, palette.accent.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Scanned ${auditReport.totalScanned} · ${auditReport.exactDuplicates} exact · ${auditReport.nearDuplicates.size} near-dupes · ${auditReport.brokenEntries.size} broken",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CrispWhite
                                )
                                if (auditReport.brokenEntries.isNotEmpty()) {
                                    Text(
                                        text = "Broken: ${auditReport.brokenEntries.take(3).joinToString(" | ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WarningAmber
                                    )
                                }
                                if (auditReport.nearDuplicates.isNotEmpty()) {
                                    val sample = auditReport.nearDuplicates.first()
                                    Text(
                                        text = "Near-dupe (${sample.similarityPct}%): \"${sample.dropText.take(48)}\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = onRemoveNearDupes,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.accentDark,
                                            contentColor = CrispWhite
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("remove_near_dupes_button")
                                    ) {
                                        Text("Remove ${auditReport.nearDuplicates.size} Near-Duplicates")
                                    }
                                } else if (auditReport.brokenEntries.isEmpty()) {
                                    Text(
                                        text = "Clean bank — zero near-duplicates or broken entries found.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnlineGreen
                                    )
                                }
                            }
                        }
                    }

                    // Split & Export by Mood / Language / Shard
                    Text(
                        text = "Split & Export Clean Pack",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ShardSplitMode.entries.forEach { mode ->
                            val selected = splitMode == mode
                            Surface(
                                onClick = { splitMode = mode },
                                color = if (selected) palette.accent.copy(alpha = 0.22f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    0.9.dp,
                                    if (selected) palette.accent else MaterialTheme.colorScheme.outline
                                ),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.testTag("split_mode_${mode.name.lowercase()}")
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) palette.accentSoft else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        sliceKeys.forEach { (key, count) ->
                            Surface(
                                onClick = {
                                    pendingSplitKey = key
                                    val safeFile = key.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                                    splitExportLauncher.launch("hoor_pack_${safeFile}.json")
                                },
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = palette.accentSoft,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "$key ($count)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMergeDialog) {
        val imported = shards.filter { !it.isBuiltin }
        val selectedShards = remember { mutableStateListOf<String>().apply { addAll(imported.take(2).map { it.shardName }) } }
        var targetName by remember { mutableStateOf("merged_clean_pack_v6") }

        AlertDialog(
            onDismissRequest = { showMergeDialog = false },
            title = { Text("Merge Imported Shards") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetName,
                        onValueChange = { targetName = it },
                        label = { Text("Target pack name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    imported.forEach { shard ->
                        val checked = shard.shardName in selectedShards
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selectedShards.remove(shard.shardName)
                                    else selectedShards.add(shard.shardName)
                                }
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (checked) selectedShards.remove(shard.shardName)
                                    else selectedShards.add(shard.shardName)
                                },
                                colors = CheckboxDefaults.colors(checkedColor = palette.accent)
                            )
                            Text("${shard.shardName} (${shard.count})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = selectedShards.size >= 2,
                    onClick = {
                        showMergeDialog = false
                        onMergeShards(selectedShards.toList(), targetName)
                    }
                ) {
                    Text("Merge & Dedupe", color = palette.accentSoft, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showMergeDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegressionTesterCard(
    report: RegressionSuiteReport?,
    isRunning: Boolean,
    onRunSuite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalChatBubblePalette.current
    var expanded by rememberSaveable { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("toggle_regression_tester_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.FactCheck,
                        contentDescription = null,
                        tint = palette.accentSoft,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "One-Click Regression Tester",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (report != null) {
                                "${report.passedCount}/${report.totalCases} passed · ${report.fallbackRatePct}% fallback · ${report.durationMs}ms"
                            } else {
                                "12 preset prompts · zero chat history pollution"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (report != null && report.passedCount == report.totalCases) OnlineGreen
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse Regression Tester" else "Expand Regression Tester",
                    tint = palette.accentSoft
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    Button(
                        onClick = onRunSuite,
                        enabled = !isRunning,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = CrispWhite
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("run_regression_suite_button")
                    ) {
                        if (isRunning) {
                            CircularProgressIndicator(
                                color = CrispWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Run 12 Scenario Tests (Isolated)")
                    }

                    if (report != null) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MoodChip(label = "Passed: ${report.passedCount}/${report.totalCases}", highlighted = report.passedCount == report.totalCases)
                            MoodChip(label = "Fallback: ${report.fallbackRatePct}%", highlighted = report.fallbackRatePct == 0)
                            MoodChip(label = "No-Repeat: ${report.noRepeatChecksPassed}/${report.noRepeatChecksTotal}", highlighted = report.noRepeatChecksPassed == report.noRepeatChecksTotal)
                        }

                        report.results.forEach { res ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    0.7.dp,
                                    if (res.passed) OnlineGreen.copy(alpha = 0.45f) else DangerRed.copy(alpha = 0.6f)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (res.passed) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                        contentDescription = if (res.passed) "Passed" else "Failed",
                                        tint = if (res.passed) OnlineGreen else DangerRed,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${res.testCase.label} → ${res.selectedCategory.label}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "\"${res.testCase.prompt}\" · ${res.ruleType}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = res.replyPreview,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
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

@Composable
fun PrivacyBackupCard(
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onWipeAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalChatBubblePalette.current
    var showWipeDialog by rememberSaveable { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackup(uri)
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Backup,
                    contentDescription = null,
                    tint = palette.accentSoft,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Privacy-Safe Backup & Reset",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Exports preferences, memory slots & Unmatched Vault as JSON.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { exportLauncher.launch("hoor_privacy_backup_v6.json") },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = CrispWhite
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_privacy_backup_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export Backup", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("import_privacy_backup_button")
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = palette.accentSoft, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import Backup", color = palette.accentSoft, maxLines = 1)
                }
            }

            OutlinedButton(
                onClick = { showWipeDialog = true },
                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wipe_local_data_button")
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Wipe Local Data", color = DangerRed, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { showWipeDialog = false },
            title = { Text("Wipe all local user data?") },
            text = {
                Text("Clears chat history, memory slots, preferences, custom in-chat photos, Unmatched Vault, and imported shards. The locked Hoor app name, bundled launcher icon, and core built-in packs remain intact.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showWipeDialog = false
                        onWipeAllData()
                    }
                ) {
                    Text("Wipe Data", color = DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PerformanceGuardCard(
    health: StorageHealthReport,
    renderedBubbleCap: Int,
    onSelectCap: (Int) -> Unit,
    onArchiveOlder: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalChatBubblePalette.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = palette.accentSoft,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Performance & Readiness Guard",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("refresh_storage_health_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh storage report",
                        tint = palette.accentSoft,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MetricTile(
                    label = "Local DB",
                    value = formatBytes(health.dbBytes),
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Media",
                    value = formatBytes(health.mediaBytes),
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Bubbles",
                    value = "${health.totalMessages}",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Timers",
                    value = "${health.activeTimers}",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Rendered Bubble Cap",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(50, 80, 150).forEach { cap ->
                        val selected = renderedBubbleCap == cap
                        Surface(
                            onClick = { onSelectCap(cap) },
                            color = if (selected) palette.accent else MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("bubble_cap_$cap")
                        ) {
                            Text(
                                text = "$cap",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) CrispWhite else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onArchiveOlder,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("archive_older_messages_button")
            ) {
                Icon(Icons.Rounded.Storage, contentDescription = null, tint = palette.accentSoft, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Archive Older Chat (Keep Latest 100)")
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = OnlineGreen, modifier = Modifier.size(15.dp))
                Text(
                    text = "Asset & Identity Readiness",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReadinessChip("Hoor Locked", health.lockedIdentityReady)
                ReadinessChip("Launcher Icon", health.launcherIconReady)
                ReadinessChip("Avatar Asset", health.avatarAssetsReady)
                ReadinessChip("Wallpaper Asset", health.wallpaperAssetsReady)
            }
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ReadinessChip(label: String, ready: Boolean) {
    Surface(
        color = if (ready) OnlineGreen.copy(alpha = 0.14f) else DangerRed.copy(alpha = 0.14f),
        border = BorderStroke(0.7.dp, if (ready) OnlineGreen.copy(alpha = 0.5f) else DangerRed.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = if (ready) "✓ $label" else "✕ $label",
            style = MaterialTheme.typography.labelSmall,
            color = if (ready) OnlineGreen else DangerRed,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}
