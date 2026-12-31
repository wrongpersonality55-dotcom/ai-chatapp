package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AvatarPreset
import com.example.data.model.ChatAppearance
import com.example.data.model.ChatBubbleTheme
import com.example.data.model.MemorySlots
import com.example.data.model.WallpaperPreset
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.LocalChatBubblePalette
import com.example.ui.theme.chatBubblePaletteFor
import java.io.File
import kotlin.math.roundToInt

/**
 * Shared procedural wallpaper renderer used in both ChatScreen and preview thumbnails.
 * Guarantees crisp dark atmospheric presets with zero baked-in fake UI elements.
 */
@Composable
fun ChatWallpaperBackdrop(
    appearance: ChatAppearance,
    darkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalChatBubblePalette.current
    val blurModifier = if (appearance.wallpaperBlurDp > 0.2f) {
        Modifier.blur(appearance.wallpaperBlurDp.dp)
    } else Modifier

    Box(modifier = modifier.background(MaterialTheme.colorScheme.background)) {
        when (appearance.wallpaperPreset) {
            WallpaperPreset.MIDNIGHT_DOODLES -> {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_chat_wallpaper)
                } else null
                AsyncImage(
                    model = R.drawable.img_chat_wallpaper,
                    contentDescription = null,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier)
                        .alpha(if (darkTheme) 0.78f else 0.10f)
                )
            }
            WallpaperPreset.FOREST_NOIR -> {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier)
                ) {
                    val w = size.width
                    val h = size.height
                    // Deep pine dusk sky
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = if (darkTheme) listOf(
                                Color(0xFF060C09),
                                Color(0xFF0E1D17),
                                Color(0xFF142B22),
                                Color(0xFF09120E)
                            ) else listOf(
                                Color(0xFFE7F0EC),
                                Color(0xFFD1E2DA),
                                Color(0xFFBED3C8)
                            )
                        )
                    )
                    // Subtle soft moonlight haze
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0x3874C69D),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.76f, h * 0.20f),
                            radius = w * 0.55f
                        ),
                        radius = w * 0.55f,
                        center = Offset(w * 0.76f, h * 0.20f)
                    )
                    // Distant soft pine ridges (layered silhouettes)
                    val ridge1 = Path().apply {
                        moveTo(0f, h * 0.68f)
                        lineTo(w * 0.12f, h * 0.60f)
                        lineTo(w * 0.24f, h * 0.66f)
                        lineTo(w * 0.38f, h * 0.56f)
                        lineTo(w * 0.53f, h * 0.65f)
                        lineTo(w * 0.70f, h * 0.58f)
                        lineTo(w * 0.85f, h * 0.64f)
                        lineTo(w, h * 0.59f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(ridge1, color = if (darkTheme) Color(0xAA0C1914) else Color(0x554B7462))

                    val ridge2 = Path().apply {
                        moveTo(0f, h * 0.78f)
                        lineTo(w * 0.18f, h * 0.70f)
                        lineTo(w * 0.33f, h * 0.76f)
                        lineTo(w * 0.50f, h * 0.68f)
                        lineTo(w * 0.68f, h * 0.75f)
                        lineTo(w * 0.88f, h * 0.69f)
                        lineTo(w, h * 0.75f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(ridge2, color = if (darkTheme) Color(0xDD070E0B) else Color(0x772D6A4F))
                    // Subtle faint fireflies/stars
                    val stars = listOf(
                        Offset(w * 0.16f, h * 0.14f),
                        Offset(w * 0.32f, h * 0.22f),
                        Offset(w * 0.58f, h * 0.11f),
                        Offset(w * 0.84f, h * 0.31f),
                        Offset(w * 0.24f, h * 0.42f),
                        Offset(w * 0.67f, h * 0.40f)
                    )
                    stars.forEach { pt ->
                        drawCircle(
                            color = if (darkTheme) Color(0x55B7E4C7) else Color(0x331B4332),
                            radius = 2.6f,
                            center = pt
                        )
                    }
                }
            }
            WallpaperPreset.OBSIDIAN_MINIMAL -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier)
                        .background(
                            Brush.verticalGradient(
                                colors = if (darkTheme) listOf(
                                    Color(0xFF070709),
                                    Color(0xFF101014),
                                    Color(0xFF08080A)
                                ) else listOf(
                                    Color(0xFFF8F8FA),
                                    Color(0xFFEEEEF1)
                                )
                            )
                        )
                )
            }
            WallpaperPreset.EMERALD_GLOW -> {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier)
                ) {
                    val w = size.width
                    val h = size.height
                    drawRect(
                        color = if (darkTheme) Color(0xFF060A07) else Color(0xFFECFDF5)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                if (darkTheme) Color(0x4015803D) else Color(0x304ADE80),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.2f, h * 0.28f),
                            radius = w * 0.72f
                        ),
                        radius = w * 0.72f,
                        center = Offset(w * 0.2f, h * 0.28f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                if (darkTheme) Color(0x30065F46) else Color(0x2810B981),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.85f, h * 0.72f),
                            radius = w * 0.65f
                        ),
                        radius = w * 0.65f,
                        center = Offset(w * 0.85f, h * 0.72f)
                    )
                }
            }
            WallpaperPreset.CUSTOM_IMAGE -> {
                val file = remember(appearance.customWallpaperPath) {
                    appearance.customWallpaperPath.takeIf { it.isNotBlank() }?.let(::File)
                }
                if (file != null && file.exists()) {
                    AsyncImage(
                        model = file,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(blurModifier)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    )
                }
            }
        }

        // Adjustable dim overlay so bubbles and text always remain effortlessly legible
        val effectiveDim = appearance.wallpaperDim.coerceIn(0f, 0.85f)
        if (effectiveDim > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        (if (darkTheme) palette.wallpaperScrimBase else Color.White)
                            .copy(alpha = effectiveDim)
                    )
            )
        }
    }
}

/**
 * Helper to resolve the active in-chat avatar model (DP).
 * Note: this affects ONLY the in-chat avatar, never the locked launcher icon.
 */
@Composable
fun rememberCompanionAvatarModel(appearance: ChatAppearance): Any {
    return remember(appearance.avatarPreset, appearance.customAvatarPath) {
        when (appearance.avatarPreset) {
            AvatarPreset.HOOR_PORTRAIT -> R.drawable.img_hoor_avatar
            AvatarPreset.CRESCENT_EMBER -> R.drawable.img_companion_avatar
            AvatarPreset.CUSTOM_PHOTO -> {
                val file = appearance.customAvatarPath.takeIf { it.isNotBlank() }?.let(::File)
                if (file != null && file.exists()) file else R.drawable.img_hoor_avatar
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatAppearanceSheet(
    appearance: ChatAppearance,
    memory: MemorySlots,
    darkTheme: Boolean,
    onDismiss: () -> Unit,
    onUpdateAppearance: (ChatAppearance) -> Unit,
    onPickCustomAvatar: (Uri) -> Unit,
    onResetCustomAvatar: () -> Unit,
    onPickCustomWallpaper: (Uri) -> Unit,
    onResetCustomWallpaper: () -> Unit,
    onSaveDisplayName: (String, String) -> Unit
) {
    val palette = LocalChatBubblePalette.current
    var nameInput by remember(memory.name) { mutableStateOf(memory.name) }
    var nickInput by remember(memory.nickname) { mutableStateOf(memory.nickname) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickCustomAvatar(uri)
    }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickCustomWallpaper(uri)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "In-Chat Appearance & Profile",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Customize your chat view only. Stored 100% offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close appearance settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Locked identity notice (no controls to change app name or launcher icon)
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = palette.accentSoft,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "App identity is locked to Hoor and its bundled launcher icon.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. User display name & nickname
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Your Display Name",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { if (it.length <= 28) nameInput = it },
                        label = { Text("Name") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = palette.accentSoft, modifier = Modifier.size(18.dp))
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            cursorColor = palette.accent,
                            focusedLabelColor = palette.accentSoft
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("appearance_name_input")
                    )
                    OutlinedTextField(
                        value = nickInput,
                        onValueChange = { if (it.length <= 24) nickInput = it },
                        label = { Text("Nickname") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            cursorColor = palette.accent,
                            focusedLabelColor = palette.accentSoft
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("appearance_nick_input")
                    )
                }
                Button(
                    onClick = { onSaveDisplayName(nameInput.trim(), nickInput.trim()) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = CrispWhite
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.End)
                        .testTag("save_appearance_name_button")
                ) {
                    Text("Save Name")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

            // 2. In-chat avatar / DP (presets + PickVisualMedia)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "In-Chat Avatar (DP)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AvatarOptionChip(
                        label = "Hoor",
                        model = R.drawable.img_hoor_avatar,
                        selected = appearance.avatarPreset == AvatarPreset.HOOR_PORTRAIT,
                        onClick = { onUpdateAppearance(appearance.copy(avatarPreset = AvatarPreset.HOOR_PORTRAIT)) },
                        modifier = Modifier.weight(1f)
                    )
                    AvatarOptionChip(
                        label = "Crescent",
                        model = R.drawable.img_companion_avatar,
                        selected = appearance.avatarPreset == AvatarPreset.CRESCENT_EMBER,
                        onClick = { onUpdateAppearance(appearance.copy(avatarPreset = AvatarPreset.CRESCENT_EMBER)) },
                        modifier = Modifier.weight(1f)
                    )
                    val hasCustomDp = appearance.customAvatarPath.isNotBlank() && File(appearance.customAvatarPath).exists()
                    Surface(
                        onClick = {
                            if (hasCustomDp && appearance.avatarPreset != AvatarPreset.CUSTOM_PHOTO) {
                                onUpdateAppearance(appearance.copy(avatarPreset = AvatarPreset.CUSTOM_PHOTO))
                            } else {
                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        },
                        color = if (appearance.avatarPreset == AvatarPreset.CUSTOM_PHOTO) palette.glowSurface
                        else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            if (appearance.avatarPreset == AvatarPreset.CUSTOM_PHOTO) 1.6.dp else 0.9.dp,
                            if (appearance.avatarPreset == AvatarPreset.CUSTOM_PHOTO) palette.accent
                            else MaterialTheme.colorScheme.outline
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("avatar_custom_picker_button")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (hasCustomDp) {
                                AsyncImage(
                                    model = File(appearance.customAvatarPath),
                                    contentDescription = "Custom in-chat avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddPhotoAlternate,
                                        contentDescription = "Upload in-chat avatar",
                                        tint = palette.accentSoft,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (hasCustomDp) "My DP" else "Upload",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
                if (appearance.customAvatarPath.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = {
                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        ) {
                            Text("Replace photo", color = palette.accentSoft)
                        }
                        TextButton(onClick = onResetCustomAvatar) {
                            Text("Reset DP", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

            // 3. Chat Bubble Theme selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Chat Bubble Theme",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                ChatBubbleTheme.entries.forEach { themeOption ->
                    val optionPalette = chatBubblePaletteFor(themeOption)
                    val selected = appearance.bubbleTheme == themeOption
                    Surface(
                        onClick = { onUpdateAppearance(appearance.copy(bubbleTheme = themeOption)) },
                        color = if (selected) optionPalette.glowSurface else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            if (selected) 1.5.dp else 0.9.dp,
                            if (selected) optionPalette.accent else MaterialTheme.colorScheme.outline
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bubble_theme_${themeOption.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Color swatch preview
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(optionPalette.userBubbleStart, optionPalette.userBubbleEnd)
                                        )
                                    )
                                    .border(1.5.dp, CrispWhite.copy(alpha = 0.25f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = CrispWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = themeOption.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) optionPalette.accentSoft else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = themeOption.description,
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

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

            // 4. Background Wallpaper Presets + Local Upload + Dim/Blur sliders
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Chat Background Wallpaper",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                val presets = listOf(
                    WallpaperPreset.MIDNIGHT_DOODLES,
                    WallpaperPreset.FOREST_NOIR,
                    WallpaperPreset.OBSIDIAN_MINIMAL,
                    WallpaperPreset.EMERALD_GLOW
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        val selected = appearance.wallpaperPreset == preset
                        Surface(
                            onClick = { onUpdateAppearance(appearance.copy(wallpaperPreset = preset)) },
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                if (selected) 2.dp else 0.8.dp,
                                if (selected) palette.accent else MaterialTheme.colorScheme.outline
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(72.dp)
                                .testTag("wallpaper_preset_${preset.name.lowercase()}")
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                ChatWallpaperBackdrop(
                                    appearance = appearance.copy(
                                        wallpaperPreset = preset,
                                        wallpaperDim = 0.15f,
                                        wallpaperBlurDp = 0f
                                    ),
                                    darkTheme = darkTheme,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .background(Color.Black.copy(alpha = 0.62f))
                                        .padding(vertical = 3.dp, horizontal = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = preset.displayName.split(" ").first(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CrispWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("upload_wallpaper_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = palette.accentSoft,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (appearance.customWallpaperPath.isNotBlank()) "Change Photo" else "Upload Photo",
                            color = palette.accentSoft
                        )
                    }
                    if (appearance.customWallpaperPath.isNotBlank()) {
                        OutlinedButton(
                            onClick = onResetCustomWallpaper,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Clear", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // Dim Slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Wallpaper Dim",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${(appearance.wallpaperDim * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accentSoft
                        )
                    }
                    Slider(
                        value = appearance.wallpaperDim,
                        onValueChange = { onUpdateAppearance(appearance.copy(wallpaperDim = it)) },
                        valueRange = 0f..0.85f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent
                        ),
                        modifier = Modifier.testTag("wallpaper_dim_slider")
                    )
                }

                // Blur Slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Wallpaper Blur",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${appearance.wallpaperBlurDp.roundToInt()} dp",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accentSoft
                        )
                    }
                    Slider(
                        value = appearance.wallpaperBlurDp,
                        onValueChange = { onUpdateAppearance(appearance.copy(wallpaperBlurDp = it)) },
                        valueRange = 0f..20f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent
                        ),
                        modifier = Modifier.testTag("wallpaper_blur_slider")
                    )
                }
            }
        }
    }
}

@Composable
private fun AvatarOptionChip(
    label: String,
    model: Any,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalChatBubblePalette.current
    val previewPainter = if (LocalInspectionMode.current && model is Int) {
        painterResource(model)
    } else null

    Surface(
        onClick = onClick,
        color = if (selected) palette.glowSurface else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            if (selected) 1.6.dp else 0.9.dp,
            if (selected) palette.accent else MaterialTheme.colorScheme.outline
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AsyncImage(
                model = model,
                contentDescription = "$label avatar",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) palette.accentSoft else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
