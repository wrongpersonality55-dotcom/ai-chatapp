package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val sender: String,
    val timestamp: Long,
    val status: String,
    val moodTag: String? = null,
    val scenarioTag: String? = null,
    val sourceShard: String? = null,
    val reactionEmoji: String? = null,
    // v4 quoted reply metadata
    val quotedMessageId: Long? = null,
    val quotedText: String? = null,
    val quotedSender: String? = null,
    // v7 inline reply quality feedback ("GOOD" / "OFF_TONE")
    val feedbackStatus: String? = null
)

@Entity(
    tableName = "reply_lines",
    indices = [
        Index(value = ["normalizedHash"], unique = true),
        Index(value = ["category"]),
        Index(value = ["shardName"])
    ]
)
data class ReplyLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val category: String,
    val keywords: String = "",
    val timeOfDay: String = "any",
    val language: String = "mix",
    val tone: String = "warm",
    val shardName: String = "core_v2_builtin",
    val isBuiltin: Boolean = true,
    val normalizedHash: String
)

@Entity(
    tableName = "reply_history",
    indices = [Index(value = ["timestamp"])]
)
data class ReplyHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lineHash: String,
    val category: String,
    val timestamp: Long
)

@Entity(tableName = "memory_slots")
data class MemorySlotEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "",
    val nickname: String = "",
    val favoriteDrink: String = "",
    val currentVibe: String = "",
    // v7 Guided First-Contact profile fields
    val age: String = "",
    val qualification: String = "",
    val work: String = "",
    val city: String = "",
    val likes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_state")
data class ChatStateEntity(
    @PrimaryKey val id: Int = 1,
    val recentMoodsCsv: String = "",
    val lastBotCategory: String = "greeting",
    val lastBotText: String = "",
    val lastUserText: String = "",
    val activeScenarioId: String? = null,
    val activeScenarioTurn: Int = 0,
    val activeScenarioBranch: String = "",
    val timeOverrideKey: String = "auto",
    val delaySpeedName: String = "NATURAL",
    val darkTheme: Boolean = true,
    // v3 additions
    val bondPoints: Int = 0,
    val showBondMeter: Boolean = true,
    val lastChatEpochMs: Long = 0L,
    val lastChatDayKey: String = "",
    val dailyStreak: Int = 0,
    val lastMoodKey: String = "neutral",
    val duplicatesSkippedTotal: Int = 0,
    // v4 addition
    val draftText: String = "",
    // v5 in-chat appearance customization (locked app name/icon stay outside DB)
    val chatThemeKey: String = "OBSIDIAN_ORANGE",
    val wallpaperPresetKey: String = "MIDNIGHT_DOODLES",
    val customWallpaperPath: String = "",
    val wallpaperDim: Float = 0.35f,
    val wallpaperBlurDp: Float = 0f,
    val avatarPresetKey: String = "HOOR_PORTRAIT",
    val customAvatarPath: String = "",
    // v7 Guided First-Contact icebreaker state
    val pendingIcebreakerKey: String = "",
    val icebreakerDismissed: Boolean = false,
    // v7.2 Love + Gentle Spoken English Coach state (off by default)
    val coachModeEnabled: Boolean = false,
    val coachLevelKey: String = "GREETINGS_SURVIVAL",
    val coachLessonIndex: Int = 0,
    val coachRetryTarget: String = "",
    // v9 Welcome / Terms & Privacy acceptance gate
    val termsAccepted: Boolean = false
)

@Entity(
    tableName = "unmatched_phrases",
    indices = [Index(value = ["normalized"], unique = true)]
)
data class UnmatchedPhraseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val phrase: String,
    val normalized: String,
    val hitCount: Int = 1,
    val lastSeenMs: Long = System.currentTimeMillis(),
    val timeOfDay: String = "any",
    // v8 General Input Understanding Pipeline metadata
    val cleaned: String = "",
    val phonetic: String = "",
    val topCandidates: String = ""
)
