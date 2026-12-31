package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.LocalChatBubblePalette
import com.example.ui.theme.OnlineGreen

/**
 * Full-screen Welcome / Home Page (first-run acceptance gate) and persistent About & Help screen.
 * Displays Hoor's locked identity (fixed name "Hoor" + bundled app icon; zero controls to alter them),
 * bilingual (Simple English + Roman Urdu) usage guide & chat rules, collapsible Privacy Policy and
 * Terms & Conditions, an offline-app install tip banner, and quick launch into Normal Chat or
 * Gentle Spoken English Coach.
 */
@Composable
fun WelcomeHomeScreen(
    isFirstRunGate: Boolean,
    termsAlreadyAccepted: Boolean,
    totalBankLines: Int,
    startInCoachDefault: Boolean,
    onEnterChat: (startCoachMode: Boolean) -> Unit,
    onOpenBackupSettings: () -> Unit,
    onWipeLocalData: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalChatBubblePalette.current
    val scrollState = rememberScrollState()

    var acceptedChecked by rememberSaveable(termsAlreadyAccepted) {
        mutableStateOf(termsAlreadyAccepted)
    }
    var launchCoachSelected by rememberSaveable(startInCoachDefault) {
        mutableStateOf(startInCoachDefault)
    }
    var showRulesExpanded by rememberSaveable { mutableStateOf(true) }
    var showPrivacyExpanded by rememberSaveable { mutableStateOf(false) }
    var showTermsExpanded by rememberSaveable { mutableStateOf(false) }
    var showWipeConfirm by rememberSaveable { mutableStateOf(false) }
    var dismissOfflineTip by rememberSaveable { mutableStateOf(false) }

    if (!isFirstRunGate && onBack != null) {
        BackHandler { onBack() }
    }

    val canProceed = !isFirstRunGate || acceptedChecked

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Subtle atmospheric radial accent glow behind Hoor's hero header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = 0.22f),
                            palette.accent.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        radius = 650f
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // Optional persistent back header when opened from Chat menu ("About & Help")
            if (!isFirstRunGate && onBack != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("about_help_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to chat",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "About & Help",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Hoor · Offline Guide, Rules & Privacy",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = palette.accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = palette.accentSoft,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "LOCAL ONLY",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentSoft,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Scrollable main content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp)
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(if (isFirstRunGate) 18.dp else 4.dp))

                // ── Hero Identity (Locked App Name "Hoor" + Bundled App Icon) ──
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(104.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(palette.glowSurface)
                        .border(1.5.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(28.dp))
                        .padding(3.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_hoor_avatar),
                        contentDescription = stringResource(R.string.cd_companion_avatar),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(25.dp))
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.companion_name),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Surface(
                            color = OnlineGreen.copy(alpha = 0.16f),
                            border = BorderStroke(0.8.dp, OnlineGreen.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OfflinePin,
                                    contentDescription = null,
                                    tint = OnlineGreen,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "100% OFFLINE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnlineGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.welcome_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.accentSoft,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Built-in offline engine ready · ${totalBankLines.coerceAtLeast(1)} reply lines on-device · Zero internet needed",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                // ── Lightweight Offline / Install Tip Banner ──────────────────
                AnimatedVisibility(visible = !dismissOfflineTip) {
                    Surface(
                        color = palette.glowSurface.copy(alpha = 0.72f),
                        border = BorderStroke(0.8.dp, palette.accent.copy(alpha = 0.38f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TipsAndUpdates,
                                contentDescription = null,
                                tint = palette.accentSoft,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Runs Offline · Pin to Home Screen",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Hoor lives locally on your phone with zero cloud servers. Keep the app icon on your home screen for instant offline access anytime.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = { dismissOfflineTip = true },
                                modifier = Modifier.testTag("dismiss_offline_tip_button")
                            ) {
                                Text("Got it", color = palette.accentSoft, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                // ── Mode Quick Toggle (Normal Chat vs Spoken English Coach) ──
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Choose where to jump in",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ModeToggleOption(
                                title = "Normal Chat",
                                subtitle = "Comfort, stories & banter",
                                icon = Icons.AutoMirrored.Rounded.Chat,
                                selected = !launchCoachSelected,
                                onClick = { launchCoachSelected = false },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("welcome_mode_normal_chat")
                            )
                            ModeToggleOption(
                                title = "English Coach",
                                subtitle = "Gentle Roman Urdu bridges",
                                icon = Icons.Rounded.School,
                                selected = launchCoachSelected,
                                onClick = { launchCoachSelected = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("welcome_mode_english_coach")
                            )
                        }
                    }
                }

                // ── Honest Rule-Based Engine Notice (Bilingual) ───────────────
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = palette.accentSoft,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Not a Cloud AI · Ye Offline Rule-Based App Hai",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Hoor is NOT a generative or cloud AI. She is a 100% offline rule-based companion powered by smart matching, phonetic cleanup, and your local JSON packs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Roman Urdu: Hoor koi cloud AI ya ChatGPT nahi hai. Ye 100% offline rule-based engine hai. Baat natural, clear, aur respectful rakhein taa ke Hoor sahi jawab de sake.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.accentSoft.copy(alpha = 0.92f)
                        )
                    }
                }

                // ── How to Use Summary Card ───────────────────────────────────
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "How to Use · Kaise Istemal Karein",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        GuideBulletRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "Moods, Philosophy & Slice-of-Life",
                            body = "Talk about low moods, project doubts, Socrates/Nietzsche/Ibn Sina, chai/bazaar stories, or quick follow-ups like \"kyun?\" & \"sach?\"."
                        )
                        GuideBulletRow(
                            icon = Icons.Rounded.Person,
                            title = "Two-Way Profile Q&A",
                            body = "Share your nickname, age, studies, work, city, or likes (all skippable). You can also ask Hoor who she is or what she likes."
                        )
                        GuideBulletRow(
                            icon = Icons.Rounded.School,
                            title = "Gentle Spoken English Coach",
                            body = "Toggle Coach anytime to turn Roman Urdu or rough English into natural spoken lines with zero judgment or streak penalties."
                        )
                        GuideBulletRow(
                            icon = Icons.Rounded.Palette,
                            title = "In-Chat Customization Only",
                            body = "Change your display name, chat DP, bubble theme, and wallpaper (with dim & blur) inside Chat Settings. Hoor's app name & launcher icon stay locked."
                        )
                    }
                }

                // ── Chat Rules & Boundaries (Collapsible) ─────────────────────
                CollapsiblePolicyCard(
                    title = "Chat Rules & Boundaries · Usool",
                    subtitle = "Respectful, natural & safe usage",
                    icon = Icons.Rounded.WarningAmber,
                    expanded = showRulesExpanded,
                    onToggle = { showRulesExpanded = !showRulesExpanded },
                    tag = "welcome_toggle_rules"
                ) {
                    PolicyItem(
                        heading = "1. Keep it natural & respectful",
                        body = "Use everyday English, Roman Urdu, Urdu script, or emojis naturally. Acha rawayya aur saaf alfaaz se matching behtar hoti hai."
                    )
                    PolicyItem(
                        heading = "2. Avoid spam or nonsense stress-testing",
                        body = "Random keyboard smashing or spamming breaks conversation flow — rule-based engines shine with real sentences and genuine topics."
                    )
                    PolicyItem(
                        heading = "3. Never enter sensitive personal secrets",
                        body = "Do NOT type passwords, CNIC/ID numbers, OTPs, banking details, or private keys inside chat or memory slots."
                    )
                }

                // ── Privacy Policy (Collapsible) ──────────────────────────────
                CollapsiblePolicyCard(
                    title = "Privacy Policy · Data Sirf Aapke Device Par",
                    subtitle = "Zero backend · Zero tracking · Zero internet",
                    icon = Icons.Rounded.Shield,
                    expanded = showPrivacyExpanded,
                    onToggle = { showPrivacyExpanded = !showPrivacyExpanded },
                    tag = "welcome_toggle_privacy"
                ) {
                    PolicyItem(
                        heading = "100% On-Device Storage",
                        body = "All messages, profile memory, drafts, preferences, custom photos, and the Unmatched / Review Vault stay strictly on your device. No servers, no analytics, no ad trackers, and no internet connection required."
                    )
                    PolicyItem(
                        heading = "Your Control: Export or Wipe Anytime",
                        body = "Aap apna data kisi bhi waqt backup JSON ke zariye export kar sakte hain ya aik tap se mukammal local wipe kar sakte hain (Hoor ki identity aur built-in core lines safe rahengi)."
                    )
                    if (!isFirstRunGate) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenBackupSettings,
                                border = BorderStroke(0.9.dp, palette.accent.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("privacy_open_backup_button")
                            ) {
                                Text("Backup / Flows", color = palette.accentSoft, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { showWipeConfirm = true },
                                border = BorderStroke(0.9.dp, DangerRed.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("privacy_wipe_local_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteForever,
                                    contentDescription = null,
                                    tint = DangerRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Wipe Data", color = DangerRed, maxLines = 1)
                            }
                        }
                    }
                }

                // ── Terms & Conditions / Disclaimer (Collapsible) ─────────────
                CollapsiblePolicyCard(
                    title = "Terms & Disclaimer · Shart-o-Sharait",
                    subtitle = "Provided \"as-is\" for companionship & practice",
                    icon = Icons.Rounded.Gavel,
                    expanded = showTermsExpanded,
                    onToggle = { showTermsExpanded = !showTermsExpanded },
                    tag = "welcome_toggle_terms"
                ) {
                    PolicyItem(
                        heading = "Companionship & Learning Only",
                        body = "Hoor is provided \"as-is\" for calm companionship, everyday motivation, journaling-style chats, and gentle spoken English practice."
                    )
                    PolicyItem(
                        heading = "Not Professional Advice",
                        body = "Hoor is NOT a substitute for medical, legal, financial, or licensed mental health advice. Mushkil ya emergency ki soorat mein hamesha kisi professional ya bharosay mand insaan se rabta karein."
                    )
                    PolicyItem(
                        heading = "Locked Identity Notice",
                        body = "The app name (\"Hoor\") and bundled launcher icon are intentionally locked for consistency and safety; in-chat display name, DP, theme, and wallpaper remain freely customizable."
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
            }

            // ── Sticky Bottom Acceptance Gate + Primary CTA ───────────────────
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .widthIn(max = 600.dp)
                        .align(Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isFirstRunGate) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { acceptedChecked = !acceptedChecked }
                                .padding(vertical = 4.dp, horizontal = 2.dp)
                                .testTag("welcome_accept_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = acceptedChecked,
                                onCheckedChange = { acceptedChecked = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = palette.accent,
                                    checkmarkColor = CrispWhite,
                                    uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("welcome_accept_checkbox")
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "I understand Hoor is an offline rule-based app and agree to the Terms & Privacy Policy.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 17.sp
                            )
                        }
                    }

                    Button(
                        onClick = { onEnterChat(launchCoachSelected) },
                        enabled = canProceed,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = CrispWhite,
                            disabledContainerColor = palette.accent.copy(alpha = 0.25f),
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("welcome_primary_cta_button")
                    ) {
                        Icon(
                            imageVector = if (launchCoachSelected) Icons.Rounded.School else Icons.AutoMirrored.Rounded.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val label = when {
                            isFirstRunGate && launchCoachSelected -> "Start English Coach"
                            isFirstRunGate -> "Start Chat"
                            launchCoachSelected -> "Continue in English Coach"
                            else -> "Continue Chat"
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = { showWipeConfirm = false },
            title = { Text("Wipe Local Data?") },
            text = {
                Text(
                    "This removes messages, profile memory, preferences, custom photos, Unmatched Vault, and imported shards on this device. Hoor's locked name, icon, and built-in packs remain intact."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showWipeConfirm = false
                        onWipeLocalData()
                    },
                    modifier = Modifier.testTag("confirm_welcome_wipe_button")
                ) {
                    Text("Wipe Everything", color = DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ModeToggleOption(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalChatBubblePalette.current
    Surface(
        onClick = onClick,
        color = if (selected) palette.accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = if (selected) 1.4.dp else 0.8.dp,
            color = if (selected) palette.accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) palette.accentSoft else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = palette.accentSoft,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun GuideBulletRow(
    icon: ImageVector,
    title: String,
    body: String
) {
    val palette = LocalChatBubblePalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(palette.accent.copy(alpha = 0.14f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.accentSoft,
                modifier = Modifier.size(16.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CollapsiblePolicyCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    tag: String,
    content: @Composable () -> Unit
) {
    val palette = LocalChatBubblePalette.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 0.9.dp,
            color = if (expanded) palette.accent.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 15.dp, vertical = 14.dp)
                    .testTag(tag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.accentSoft,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse section" else "Expand section",
                    tint = palette.accentSoft
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 15.dp, end = 15.dp, bottom = 15.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    content()
                }
            }
        }
    }
}

@Composable
private fun PolicyItem(
    heading: String,
    body: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = heading,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
