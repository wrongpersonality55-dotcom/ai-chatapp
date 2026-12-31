package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatAuditSuiteReport
import com.example.data.model.TranscriptAuditSummary
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.LocalChatBubblePalette
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatAuditSuiteCard(
    report: ChatAuditSuiteReport?,
    isRunning: Boolean,
    onRunSuite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalChatBubblePalette.current
    var expanded by rememberSaveable { mutableStateOf(true) }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("toggle_v7_audit_suite_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.PlaylistAddCheck,
                        contentDescription = null,
                        tint = palette.accentSoft,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "6-Scenario Chat Audit (v7)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (report != null) {
                                "${report.passedScenarios}/${report.scenarioCount} passed · ${report.fallbackRatePct}% fallback · ${report.durationMs}ms"
                            } else {
                                "Isolated multi-turn check · zero chat history pollution"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (report != null && report.passedScenarios == report.scenarioCount) OnlineGreen
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse 6-Scenario Audit" else "Expand 6-Scenario Audit",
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
                            .testTag("run_v7_chat_audit_button")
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
                        Text("Run 6-Scenario Multi-Turn Audit")
                    }

                    if (report != null) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MoodChip("Passed: ${report.passedScenarios}/${report.scenarioCount}", report.passedScenarios == report.scenarioCount)
                            MoodChip("Fallback: ${report.fallbackRatePct}%", report.fallbackCount == 0)
                            MoodChip("No-Repeat: ${report.noRepeatPassed}/${report.noRepeatTotal}", report.noRepeatPassed == report.noRepeatTotal)
                            MoodChip("Guardrails: ${report.guardrailTriggerCount}", report.guardrailTriggerCount > 0)
                        }

                        report.scenarios.forEach { scenarioRes ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (scenarioRes.passedAllSteps) OnlineGreen.copy(alpha = 0.45f)
                                    else DangerRed.copy(alpha = 0.55f)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(11.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (scenarioRes.passedAllSteps) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                            contentDescription = if (scenarioRes.passedAllSteps) "Passed" else "Failed",
                                            tint = if (scenarioRes.passedAllSteps) OnlineGreen else DangerRed,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = scenarioRes.spec.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    scenarioRes.steps.forEach { step ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 22.dp),
                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                        ) {
                                            val interruptTag = if (step.timerInterrupted) " + \"${step.mergedInterruptPrompt}\" (interrupt OK)" else ""
                                            Text(
                                                text = "T${step.stepIndex}: \"${step.userPrompt}\"$interruptTag",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "→ ${step.selectedCategory.label} · ${step.sourceShard.removePrefix("scenario:").take(18)} · ${if (step.noRepeatPassed) "No-repeat ✓" else "Repeat!"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (step.passed) palette.accentSoft else DangerRed
                                            )
                                            if (step.guardrailNotes.isNotEmpty()) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Shield,
                                                        contentDescription = null,
                                                        tint = OnlineGreen,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                    Text(
                                                        text = step.guardrailNotes.first(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = OnlineGreen,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Text(
                                                text = step.replyPreview,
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TranscriptAuditCard(
    summary: TranscriptAuditSummary,
    onSelectWindow: (Int) -> Unit,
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.Assessment,
                        contentDescription = null,
                        tint = palette.accentSoft,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Transcript Checker",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(20, 35, 50).forEach { win ->
                        val selected = summary.windowRequested == win
                        Surface(
                            onClick = { onSelectWindow(win) },
                            color = if (selected) palette.accent else MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("transcript_window_$win")
                        ) {
                            Text(
                                text = "$win",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) CrispWhite else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = "Auditing last ${summary.totalAudited} messages (${summary.userMessages} you · ${summary.botMessages} Hoor)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MoodChip("Fallback: ${summary.fallbackCount} (${summary.fallbackRatePct}%)", summary.fallbackCount == 0)
                MoodChip("Good: ${summary.goodCount}", summary.goodCount > 0)
                MoodChip("Off-Tone: ${summary.offToneCount}", summary.offToneCount > 0)
                MoodChip("Review Queue: ${summary.queuedReviewCount}", summary.queuedReviewCount > 0)
            }

            if (summary.moodDistribution.isEmpty()) {
                Text(
                    text = "Send a few messages to see mood distribution and reply quality stats.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "Mood Distribution",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                summary.moodDistribution.take(7).forEach { stat ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stat.moodLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${stat.count} (${stat.sharePct}%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (stat.sharePct / 100f).coerceIn(0.03f, 1f) },
                            color = if (stat.moodLabel.equals("Fallback", ignoreCase = true)) DangerRed else palette.accent,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(99.dp))
                        )
                    }
                }
            }

            if (summary.recentOffTonePreviews.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                Text(
                    text = "Recent Off-Tone Flagged",
                    style = MaterialTheme.typography.labelMedium,
                    color = WarningAmber
                )
                summary.recentOffTonePreviews.forEach { preview ->
                    Text(
                        text = "• $preview",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranscriptAuditBottomSheet(
    summary: TranscriptAuditSummary,
    onSelectWindow: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            TranscriptAuditCard(
                summary = summary,
                onSelectWindow = onSelectWindow
            )
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
