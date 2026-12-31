package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Interests
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import com.example.data.model.MemorySlots
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmberOrangeGlow
import com.example.ui.theme.EmberOrangeSoft

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemoryScreen(
    memory: MemorySlots,
    onSaveMemory: (MemorySlots) -> Unit,
    onForgetAllMemory: () -> Unit,
    onRestartIcebreaker: () -> Unit,
    modifier: Modifier = Modifier
) {
    var name by rememberSaveable { mutableStateOf(memory.name) }
    var nickname by rememberSaveable { mutableStateOf(memory.nickname) }
    var age by rememberSaveable { mutableStateOf(memory.age) }
    var qualification by rememberSaveable { mutableStateOf(memory.qualification) }
    var work by rememberSaveable { mutableStateOf(memory.work) }
    var city by rememberSaveable { mutableStateOf(memory.city) }
    var likes by rememberSaveable { mutableStateOf(memory.likes) }
    var favoriteDrink by rememberSaveable { mutableStateOf(memory.favoriteDrink) }
    var currentVibe by rememberSaveable { mutableStateOf(memory.currentVibe) }
    var showForgetDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(memory) {
        name = memory.name
        nickname = memory.nickname
        age = memory.age
        qualification = memory.qualification
        work = memory.work
        city = memory.city
        likes = memory.likes
        favoriteDrink = memory.favoriteDrink
        currentVibe = memory.currentVibe
    }

    val vibePresets = listOf("Chill", "Late-night cozy", "Focused", "Playful", "Low-energy", "Overthinking")
    val previewName = nickname.trim().ifBlank { name.trim() }
    val previewDrink = favoriteDrink.trim().ifBlank { "chai" }
    val previewVibe = currentVibe.trim().ifBlank { "chill" }
    val previewCity = city.trim()
    val previewWork = work.trim()
    val previewLine = buildString {
        append("Hey")
        if (previewName.isNotBlank()) append(" $previewName")
        if (previewCity.isNotBlank()) append(" from $previewCity")
        append(" — grabbing some $previewDrink sounds right")
        if (previewWork.isNotBlank()) append(" after $previewWork")
        append(" for this ${previewVibe.lowercase()} mood. 🧡")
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
                    text = "Local Memory Slots",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = EmberOrangeSoft,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Stored 100% offline on this device. Zero cloud, zero tracking.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Live Weaving Preview Card
        item {
            Surface(
                color = EmberOrangeGlow.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(EmberOrange.copy(alpha = 0.25f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = EmberOrangeSoft,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "How Hoor weaves your memory",
                            style = MaterialTheme.typography.labelLarge,
                            color = CrispWhite
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = previewLine,
                        style = MaterialTheme.typography.bodyLarge,
                        color = CrispWhite
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val totalFilled = listOf(name, nickname, age, qualification, work, city, likes, favoriteDrink, currentVibe).count { it.isNotBlank() }
                    val coreFilled = listOf(previewName, age, qualification, work, city, likes).count { it.isNotBlank() }
                    Text(
                        text = "Filled slots: $totalFilled / 9 (Intro profile: $coreFilled / 6) · woven naturally without spamming.",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmberOrangeSoft
                    )
                }
            }
        }

        // Slot inputs card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmberOrange,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        cursorColor = EmberOrange,
                        focusedLabelColor = EmberOrangeSoft
                    )

                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 28) name = it },
                        label = { Text("Name") },
                        placeholder = { Text("e.g., Ayesha or Hamza") },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = EmberOrangeSoft) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("memory_name_input")
                    )

                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { if (it.length <= 24) nickname = it },
                        label = { Text("Nickname (used first in replies)") },
                        placeholder = { Text("e.g., Ash, Champ, Yaar") },
                        leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null, tint = EmberOrangeSoft) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("memory_nickname_input")
                    )

                    OutlinedTextField(
                        value = age,
                        onValueChange = { if (it.length <= 3 && it.all { ch -> ch.isDigit() }) age = it },
                        label = { Text("Age") },
                        placeholder = { Text("e.g., 24") },
                        leadingIcon = { Icon(Icons.Rounded.Cake, contentDescription = null, tint = EmberOrangeSoft) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("memory_age_input")
                    )

                    OutlinedTextField(
                        value = qualification,
                        onValueChange = { if (it.length <= 40) qualification = it },
                        label = { Text("Qualification / Education") },
                        placeholder = { Text("e.g., BS Computer Science") },
                        leadingIcon = { Icon(Icons.Rounded.School, contentDescription = null, tint = EmberOrangeSoft) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("memory_qualification_input")
                    )

                    OutlinedTextField(
                        value = work,
                        onValueChange = { if (it.length <= 40) work = it },
                        label = { Text("Work / Daily Focus") },
                        placeholder = { Text("e.g., Android developer, student, designer") },
                        leadingIcon = { Icon(Icons.Rounded.WorkOutline, contentDescription = null, tint = EmberOrangeSoft) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("memory_work_input")
                    )

                    OutlinedTextField(
                        value = city,
                        onValueChange = { if (it.length <= 28) city = it },
                        label = { Text("City / Where you live") },
                        placeholder = { Text("e.g., Lahore, Karachi, London") },
                        leadingIcon = { Icon(Icons.Rounded.LocationCity, contentDescription = null, tint = EmberOrangeSoft) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("memory_city_input")
                    )

                    OutlinedTextField(
                        value = likes,
                        onValueChange = { if (it.length <= 48) likes = it },
                        label = { Text("Likes / Favorites (food, music, hobbies)") },
                        placeholder = { Text("e.g., biryani, lo-fi music, evening walks") },
                        leadingIcon = { Icon(Icons.Rounded.Interests, contentDescription = null, tint = EmberOrangeSoft) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("memory_likes_input")
                    )

                    OutlinedTextField(
                        value = favoriteDrink,
                        onValueChange = { if (it.length <= 32) favoriteDrink = it },
                        label = { Text("Favorite drink or snack") },
                        placeholder = { Text("e.g., masala chai, cold coffee, samosa") },
                        leadingIcon = { Icon(Icons.Rounded.LocalCafe, contentDescription = null, tint = EmberOrangeSoft) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("memory_drink_input")
                    )

                    OutlinedTextField(
                        value = currentVibe,
                        onValueChange = { if (it.length <= 32) currentVibe = it },
                        label = { Text("Current vibe") },
                        placeholder = { Text("e.g., cozy late-night, tired, focused") },
                        leadingIcon = { Icon(Icons.Rounded.FavoriteBorder, contentDescription = null, tint = EmberOrangeSoft) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("memory_vibe_input")
                    )

                    Text(
                        text = "Quick vibe presets",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        vibePresets.forEach { preset ->
                            val selected = currentVibe.equals(preset, ignoreCase = true)
                            Surface(
                                onClick = { currentVibe = preset },
                                color = if (selected) EmberOrange.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (selected) EmberOrange else MaterialTheme.colorScheme.outline
                                ),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = preset,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) EmberOrangeSoft else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = {
                            onSaveMemory(
                                MemorySlots(
                                    name = name.trim(),
                                    nickname = nickname.trim(),
                                    favoriteDrink = favoriteDrink.trim(),
                                    currentVibe = currentVibe.trim(),
                                    age = age.trim(),
                                    qualification = qualification.trim(),
                                    work = work.trim(),
                                    city = city.trim(),
                                    likes = likes.trim()
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmberOrange,
                            contentColor = CrispWhite
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_memory_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Memory Slots", style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = onRestartIcebreaker,
                        border = BorderStroke(1.dp, EmberOrange.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EmberOrangeSoft),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("restart_icebreaker_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Restart Guided Intro in Chat", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Forget / Reset Memory button
        item {
            OutlinedButton(
                onClick = { showForgetDialog = true },
                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("forget_memory_button")
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Forget / Reset Memory", style = MaterialTheme.typography.labelLarge)
            }
        }

        item { Spacer(modifier = Modifier.height(10.dp)) }
    }

    if (showForgetDialog) {
        AlertDialog(
            onDismissRequest = { showForgetDialog = false },
            title = { Text("Forget all memory slots?") },
            text = {
                Text("This permanently clears your saved name, nickname, favorite drink/snack, and current vibe from local offline storage.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showForgetDialog = false
                        name = ""
                        nickname = ""
                        age = ""
                        qualification = ""
                        work = ""
                        city = ""
                        likes = ""
                        favoriteDrink = ""
                        currentVibe = ""
                        onForgetAllMemory()
                    }
                ) {
                    Text("Forget All", color = DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
