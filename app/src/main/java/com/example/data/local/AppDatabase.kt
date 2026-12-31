package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        MessageEntity::class,
        ReplyLineEntity::class,
        ReplyHistoryEntity::class,
        MemorySlotEntity::class,
        ChatStateEntity::class,
        UnmatchedPhraseEntity::class
    ],
    version = 9,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun messageDao(): MessageDao
    abstract fun replyLineDao(): ReplyLineDao
    abstract fun replyHistoryDao(): ReplyHistoryDao
    abstract fun memoryDao(): MemoryDao
    abstract fun chatStateDao(): ChatStateDao
    abstract fun unmatchedPhraseDao(): UnmatchedPhraseDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE messages ADD COLUMN reactionEmoji TEXT")
                db.execSQL("ALTER TABLE chat_state ADD COLUMN bondPoints INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE chat_state ADD COLUMN showBondMeter INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE chat_state ADD COLUMN lastChatEpochMs INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE chat_state ADD COLUMN lastChatDayKey TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE chat_state ADD COLUMN dailyStreak INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE chat_state ADD COLUMN lastMoodKey TEXT NOT NULL DEFAULT 'neutral'")
                db.execSQL("ALTER TABLE chat_state ADD COLUMN duplicatesSkippedTotal INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Non-destructive migration to v4 (Room v3).
         * Adds quoted reply columns, unsent draft persistence, and Unmatched Vault table.
         */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE messages ADD COLUMN quotedMessageId INTEGER")
                db.execSQL("ALTER TABLE messages ADD COLUMN quotedText TEXT")
                db.execSQL("ALTER TABLE messages ADD COLUMN quotedSender TEXT")
                db.execSQL("ALTER TABLE chat_state ADD COLUMN draftText TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS unmatched_phrases (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        phrase TEXT NOT NULL,
                        normalized TEXT NOT NULL,
                        hitCount INTEGER NOT NULL,
                        lastSeenMs INTEGER NOT NULL,
                        timeOfDay TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_unmatched_phrases_normalized ON unmatched_phrases(normalized)"
                )
            }
        }

        /**
         * Non-destructive migration to v5 (Room v4).
         * Adds in-chat appearance fields (bubble theme, wallpaper preset/path/dim/blur, avatar preset/path).
         */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_state ADD COLUMN chatThemeKey TEXT NOT NULL DEFAULT 'OBSIDIAN_ORANGE'")
                db.execSQL("ALTER TABLE chat_state ADD COLUMN wallpaperPresetKey TEXT NOT NULL DEFAULT 'MIDNIGHT_DOODLES'")
                db.execSQL("ALTER TABLE chat_state ADD COLUMN customWallpaperPath TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE chat_state ADD COLUMN wallpaperDim REAL NOT NULL DEFAULT 0.35")
                db.execSQL("ALTER TABLE chat_state ADD COLUMN wallpaperBlurDp REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE chat_state ADD COLUMN avatarPresetKey TEXT NOT NULL DEFAULT 'HOOR_PORTRAIT'")
                db.execSQL("ALTER TABLE chat_state ADD COLUMN customAvatarPath TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * Non-destructive migration to v7 (Room v5).
         * Adds inline feedback status ("GOOD" / "OFF_TONE") on assistant message bubbles.
         */
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE messages ADD COLUMN feedbackStatus TEXT")
            }
        }

        /**
         * Non-destructive migration to v7.1 (Room v6).
         * Adds guided first-contact profile fields and icebreaker progress state.
         */
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE memory_slots ADD COLUMN age TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE memory_slots ADD COLUMN qualification TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE memory_slots ADD COLUMN work TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE memory_slots ADD COLUMN city TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE memory_slots ADD COLUMN likes TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE chat_state ADD COLUMN pendingIcebreakerKey TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE chat_state ADD COLUMN icebreakerDismissed INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Non-destructive migration to v7.2 (Room v7).
         * Adds Gentle Spoken English Coach mode state (off by default).
         */
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_state ADD COLUMN coachModeEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE chat_state ADD COLUMN coachLevelKey TEXT NOT NULL DEFAULT 'GREETINGS_SURVIVAL'")
                db.execSQL("ALTER TABLE chat_state ADD COLUMN coachLessonIndex INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE chat_state ADD COLUMN coachRetryTarget TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * Non-destructive migration to v8 (Room v8).
         * Adds cleaned, phonetic, and topCandidates metadata to unmatched_phrases.
         */
        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE unmatched_phrases ADD COLUMN cleaned TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE unmatched_phrases ADD COLUMN phonetic TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE unmatched_phrases ADD COLUMN topCandidates TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * Non-destructive migration to v9 (Room v9).
         * Adds termsAccepted flag for the first-run Welcome / Terms & Privacy gate.
         */
        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_state ADD COLUMN termsAccepted INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ember_chat_v2.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
