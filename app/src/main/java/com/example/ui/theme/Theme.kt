package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.ChatBubbleTheme

@Immutable
data class ChatBubblePalette(
    val theme: ChatBubbleTheme,
    val accent: Color,
    val accentDark: Color,
    val accentSoft: Color,
    val glowSurface: Color,
    val userBubbleStart: Color,
    val userBubbleEnd: Color,
    val userBubbleText: Color,
    val readTickTint: Color,
    val botBubbleColor: Color,
    val botBubbleBorder: Color,
    val wallpaperScrimBase: Color
)

private val ObsidianOrangePalette = ChatBubblePalette(
    theme = ChatBubbleTheme.OBSIDIAN_ORANGE,
    accent = EmberOrange,
    accentDark = EmberOrangeDark,
    accentSoft = EmberOrangeSoft,
    glowSurface = EmberOrangeGlow,
    userBubbleStart = EmberOrange,
    userBubbleEnd = EmberOrangeDark,
    userBubbleText = CrispWhite,
    readTickTint = Color(0xFFFFEDD5),
    botBubbleColor = CardSurface,
    botBubbleBorder = SubtleBorder,
    wallpaperScrimBase = ObsidianBlack
)

private val DarkGreenBlackPalette = ChatBubblePalette(
    theme = ChatBubbleTheme.DARK_GREEN_BLACK,
    accent = EmeraldPrimary,
    accentDark = EmeraldDark,
    accentSoft = EmeraldSoft,
    glowSurface = EmeraldGlow,
    userBubbleStart = EmeraldPrimary,
    userBubbleEnd = EmeraldDark,
    userBubbleText = CrispWhite,
    readTickTint = Color(0xFFDCFCE7),
    botBubbleColor = EmeraldCard,
    botBubbleBorder = EmeraldBorder,
    wallpaperScrimBase = EmeraldBlackBg
)

private val ForestNoirPalette = ChatBubblePalette(
    theme = ChatBubbleTheme.FOREST_NOIR,
    accent = ForestPrimary,
    accentDark = ForestDark,
    accentSoft = ForestSoft,
    glowSurface = ForestGlow,
    userBubbleStart = ForestPrimary,
    userBubbleEnd = ForestDark,
    userBubbleText = CrispWhite,
    readTickTint = Color(0xFFD8F3DC),
    botBubbleColor = ForestCard,
    botBubbleBorder = ForestBorder,
    wallpaperScrimBase = ForestBg
)

val LocalChatBubblePalette = staticCompositionLocalOf { ObsidianOrangePalette }

fun chatBubblePaletteFor(theme: ChatBubbleTheme): ChatBubblePalette = when (theme) {
    ChatBubbleTheme.OBSIDIAN_ORANGE -> ObsidianOrangePalette
    ChatBubbleTheme.DARK_GREEN_BLACK -> DarkGreenBlackPalette
    ChatBubbleTheme.FOREST_NOIR -> ForestNoirPalette
}

private val EmberDarkColorScheme = darkColorScheme(
    primary = EmberOrange,
    onPrimary = CrispWhite,
    primaryContainer = EmberOrangeDark,
    onPrimaryContainer = CrispWhite,
    secondary = EmberOrangeSoft,
    onSecondary = ObsidianBlack,
    secondaryContainer = EmberOrangeGlow,
    onSecondaryContainer = EmberOrangeSoft,
    tertiary = SoftWhite,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = CrispWhite,
    surface = CharcoalSurface,
    onSurface = CrispWhite,
    surfaceVariant = CardSurface,
    onSurfaceVariant = MutedGray,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = CardSurface,
    surfaceContainerHigh = ElevatedSurface,
    surfaceContainerHighest = SubtleBorder,
    outline = SubtleBorder,
    outlineVariant = ElevatedSurface,
    error = DangerRed,
    onError = CrispWhite,
)

private val DarkGreenColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = CrispWhite,
    primaryContainer = EmeraldDark,
    onPrimaryContainer = CrispWhite,
    secondary = EmeraldSoft,
    onSecondary = EmeraldBlackBg,
    secondaryContainer = EmeraldGlow,
    onSecondaryContainer = EmeraldSoft,
    tertiary = SoftWhite,
    onTertiary = EmeraldBlackBg,
    background = EmeraldBlackBg,
    onBackground = CrispWhite,
    surface = EmeraldSurface,
    onSurface = CrispWhite,
    surfaceVariant = EmeraldCard,
    onSurfaceVariant = MutedGray,
    surfaceContainerLowest = EmeraldBlackBg,
    surfaceContainerLow = EmeraldSurface,
    surfaceContainer = EmeraldCard,
    surfaceContainerHigh = EmeraldElevated,
    surfaceContainerHighest = EmeraldBorder,
    outline = EmeraldBorder,
    outlineVariant = EmeraldElevated,
    error = DangerRed,
    onError = CrispWhite,
)

private val ForestNoirColorScheme = darkColorScheme(
    primary = ForestPrimary,
    onPrimary = CrispWhite,
    primaryContainer = ForestDark,
    onPrimaryContainer = CrispWhite,
    secondary = ForestSoft,
    onSecondary = ForestBg,
    secondaryContainer = ForestGlow,
    onSecondaryContainer = ForestSoft,
    tertiary = SoftWhite,
    onTertiary = ForestBg,
    background = ForestBg,
    onBackground = CrispWhite,
    surface = ForestSurface,
    onSurface = CrispWhite,
    surfaceVariant = ForestCard,
    onSurfaceVariant = MutedGray,
    surfaceContainerLowest = ForestBg,
    surfaceContainerLow = ForestSurface,
    surfaceContainer = ForestCard,
    surfaceContainerHigh = ForestElevated,
    surfaceContainerHighest = ForestBorder,
    outline = ForestBorder,
    outlineVariant = ForestElevated,
    error = DangerRed,
    onError = CrispWhite,
)

private fun lightSchemeFor(palette: ChatBubblePalette): ColorScheme = lightColorScheme(
    primary = palette.accent,
    onPrimary = CrispWhite,
    primaryContainer = palette.accentDark,
    onPrimaryContainer = CrispWhite,
    secondary = palette.accentDark,
    onSecondary = CrispWhite,
    background = LightBg,
    onBackground = InkBlack,
    surface = LightSurface,
    onSurface = InkBlack,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = LightBorder,
    error = DangerRed,
    onError = CrispWhite,
)

val EmberShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun EmberChatTheme(
    darkTheme: Boolean = true,
    chatBubbleTheme: ChatBubbleTheme = ChatBubbleTheme.OBSIDIAN_ORANGE,
    content: @Composable () -> Unit,
) {
    val palette = chatBubblePaletteFor(chatBubbleTheme)
    val colorScheme = if (darkTheme) {
        when (chatBubbleTheme) {
            ChatBubbleTheme.OBSIDIAN_ORANGE -> EmberDarkColorScheme
            ChatBubbleTheme.DARK_GREEN_BLACK -> DarkGreenColorScheme
            ChatBubbleTheme.FOREST_NOIR -> ForestNoirColorScheme
        }
    } else {
        lightSchemeFor(palette)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalChatBubblePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EmberTypography,
            shapes = EmberShapes,
            content = content
        )
    }
}

