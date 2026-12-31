package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.R
import com.example.data.model.ActiveScenarioState
import com.example.data.model.BubbleFeedback
import com.example.data.model.ChatMessage
import com.example.data.model.MessageSender
import com.example.data.model.MessageStatus
import com.example.data.model.PresenceStage
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.LocalChatBubblePalette
import com.example.ui.theme.OnlineGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val timeFormatter = SimpleDateFormat("HH:mm", Locale.getDefault())

fun formatTimestamp(millis: Long): String = timeFormatter.format(Date(millis))

@Composable
fun ChatMessageItem(
    message: ChatMessage,
    isHighlighted: Boolean = false,
    onQuoteClick: (Long) -> Unit = {},
    onFeedback: (Long, BubbleFeedback) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    when (message.sender) {
        MessageSender.SYSTEM -> SystemPill(message.text, modifier)
        MessageSender.USER -> UserBubble(message, isHighlighted, modifier)
        MessageSender.BOT -> BotBubble(message, isHighlighted, onQuoteClick, onFeedback, modifier)
    }
}

@Composable
private fun SystemPill(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp, horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun UserBubble(
    message: ChatMessage,
    isHighlighted: Boolean,
    modifier: Modifier = Modifier
) {
    val hasReaction = !message.reactionEmoji.isNullOrBlank()
    val palette = LocalChatBubblePalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(if (isHighlighted) palette.accent.copy(alpha = 0.14f) else Color.Transparent)
            .padding(
                start = 12.dp,
                end = 12.dp,
                top = 3.dp,
                bottom = if (hasReaction) 12.dp else 3.dp
            ),
        horizontalArrangement = Arrangement.End
    ) {
        val bubbleShape = RoundedCornerShape(
            topStart = 18.dp,
            topEnd = 18.dp,
            bottomStart = 18.dp,
            bottomEnd = 4.dp
        )
        Box(modifier = Modifier.widthIn(max = 296.dp)) {
            Box(
                modifier = Modifier
                    .clip(bubbleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(palette.userBubbleStart, palette.userBubbleEnd)
                        )
                    )
                    .padding(horizontal = 13.dp, vertical = 9.dp)
            ) {
                Column {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.userBubbleText
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = formatTimestamp(message.timestamp),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = palette.userBubbleText.copy(alpha = 0.82f)
                        )
                        val tickIcon = when (message.status) {
                            MessageStatus.SENT -> Icons.Rounded.Done
                            MessageStatus.DELIVERED, MessageStatus.READ -> Icons.Rounded.DoneAll
                        }
                        val tickTint = when (message.status) {
                            MessageStatus.SENT -> palette.userBubbleText.copy(alpha = 0.6f)
                            MessageStatus.DELIVERED -> palette.userBubbleText.copy(alpha = 0.72f)
                            MessageStatus.READ -> palette.readTickTint
                        }
                        Icon(
                            imageVector = tickIcon,
                            contentDescription = message.status.name.lowercase().replaceFirstChar { it.uppercase() },
                            tint = tickTint,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            if (hasReaction) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = 8.dp, y = 11.dp)
                        .testTag("reaction_badge_${message.id}")
                ) {
                    Text(
                        text = message.reactionEmoji,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BotBubble(
    message: ChatMessage,
    isHighlighted: Boolean,
    onQuoteClick: (Long) -> Unit,
    onFeedback: (Long, BubbleFeedback) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalChatBubblePalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(if (isHighlighted) palette.accent.copy(alpha = 0.14f) else Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.Start
    ) {
        val bubbleShape = RoundedCornerShape(
            topStart = 18.dp,
            topEnd = 18.dp,
            bottomStart = 4.dp,
            bottomEnd = 18.dp
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = bubbleShape,
            border = BorderStroke(
                if (isHighlighted) 1.4.dp else 0.8.dp,
                if (isHighlighted) palette.accent else MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier.widthIn(max = 304.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)) {
                // Clickable Quoted Reply Snippet
                val quotedId = message.quotedMessageId
                val quotedText = message.quotedText
                if (quotedId != null && !quotedText.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 7.dp)
                            .clickable { onQuoteClick(quotedId) }
                            .testTag("quoted_snippet_${message.id}")
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(38.dp)
                                    .background(palette.accent)
                            )
                            Column(
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                                    .weight(1f)
                            ) {
                                Text(
                                    text = message.quotedSender ?: "You",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentSoft,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = quotedText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (!message.scenarioTag.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = palette.accentSoft,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = message.scenarioTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentSoft,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Safe plain text rendering (equivalent to textContent)
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val meta = buildString {
                        if (!message.moodTag.isNullOrBlank()) append(message.moodTag)
                        if (!message.sourceShard.isNullOrBlank() && message.sourceShard != "core_v2_builtin") {
                            if (isNotEmpty()) append(" · ")
                            append(message.sourceShard.removePrefix("scenario:").take(18))
                        }
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = if (meta.contains("Follow-up")) palette.accentSoft else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatTimestamp(message.timestamp),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // v7 compact inline Good / Off-Tone tags
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val goodSelected = message.feedbackStatus == BubbleFeedback.GOOD
                    val offToneSelected = message.feedbackStatus == BubbleFeedback.OFF_TONE

                    Surface(
                        onClick = { onFeedback(message.id, BubbleFeedback.GOOD) },
                        color = if (goodSelected) OnlineGreen.copy(alpha = 0.22f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
                        border = BorderStroke(
                            0.6.dp,
                            if (goodSelected) OnlineGreen.copy(alpha = 0.7f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                        ),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("bubble_good_${message.id}")
                    ) {
                        Text(
                            text = if (goodSelected) "✓ Good" else "Good",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (goodSelected) OnlineGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Surface(
                        onClick = { onFeedback(message.id, BubbleFeedback.OFF_TONE) },
                        color = if (offToneSelected) DangerRed.copy(alpha = 0.2f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
                        border = BorderStroke(
                            0.6.dp,
                            if (offToneSelected) DangerRed.copy(alpha = 0.7f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                        ),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("bubble_offtone_${message.id}")
                    ) {
                        Text(
                            text = if (offToneSelected) "! Off-Tone" else "Off-Tone",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (offToneSelected) DangerRed else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StagedPresenceBubble(
    stage: PresenceStage,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = stage != PresenceStage.ONLINE,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150)),
        modifier = modifier
    ) {
        val transition = rememberInfiniteTransition(label = "dots")
        val dot1 by transition.animateFloat(
            initialValue = 0f,
            targetValue = -3.5f,
            animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
            label = "d1"
        )
        val dot2 by transition.animateFloat(
            initialValue = 0f,
            targetValue = -3.5f,
            animationSpec = infiniteRepeatable(tween(420, delayMillis = 120), RepeatMode.Reverse),
            label = "d2"
        )
        val dot3 by transition.animateFloat(
            initialValue = 0f,
            targetValue = -3.5f,
            animationSpec = infiniteRepeatable(tween(420, delayMillis = 240), RepeatMode.Reverse),
            label = "d3"
        )

        val palette = LocalChatBubblePalette.current
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.Start
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = 4.dp,
                    bottomEnd = 18.dp
                ),
                border = BorderStroke(0.8.dp, palette.accent.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stage.statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accentSoft,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val color = when (stage) {
                            PresenceStage.READING -> MaterialTheme.colorScheme.onSurfaceVariant
                            PresenceStage.THINKING -> palette.accentSoft
                            PresenceStage.TYPING -> palette.accent
                            PresenceStage.ONLINE -> Color.Transparent
                        }
                        listOf(dot1, dot2, dot3).forEach { yOffset ->
                            Box(
                                modifier = Modifier
                                    .offset(y = yOffset.dp)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActiveScenarioBanner(
    active: ActiveScenarioState,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalChatBubblePalette.current
    Surface(
        color = palette.glowSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = palette.accentSoft,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = active.scenarioId.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = CrispWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    repeat(active.scenarioId.totalTurns) { index ->
                        val step = index + 1
                        Box(
                            modifier = Modifier
                                .size(width = if (step == active.turn) 16.dp else 7.dp, height = 5.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(
                                    if (step <= active.turn) palette.accent else CrispWhite.copy(alpha = 0.25f)
                                )
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Turn ${active.turn}/${active.scenarioId.totalTurns}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentSoft
                    )
                }
            }
            IconButton(
                onClick = onExit,
                modifier = Modifier.testTag("exit_scenario_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_exit_scenario),
                    tint = CrispWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun MoodChip(
    label: String,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalChatBubblePalette.current
    Surface(
        color = if (highlighted) palette.accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            0.8.dp,
            if (highlighted) palette.accent.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline
        ),
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlighted) palette.accentSoft else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun TimeBadgePill(
    label: String,
    isOverride: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalChatBubblePalette.current
    Surface(
        onClick = onClick,
        color = if (isOverride) palette.accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (isOverride) palette.accent else MaterialTheme.colorScheme.outline
        ),
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
            .alpha(0.98f)
            .testTag("time_override_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = stringResource(R.string.cd_time_override),
                tint = if (isOverride) palette.accentSoft else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isOverride) palette.accentSoft else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
