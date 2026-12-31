package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class ShardCountRow(
    val shardName: String,
    val count: Int,
    val isBuiltin: Boolean
)

data class CategoryCountRow(
    val category: String,
    val count: Int
)

data class LanguageCountRow(
    val language: String,
    val count: Int
)

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages ORDER BY timestamp ASC, id ASC")
    fun observeAll(): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MessageEntity): Long

    @Query("UPDATE messages SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("UPDATE messages SET reactionEmoji = :emoji WHERE id = :id")
    suspend fun updateReaction(id: Long, emoji: String?)

    @Query("UPDATE messages SET feedbackStatus = :feedback WHERE id = :id")
    suspend fun updateFeedback(id: Long, feedback: String?)

    @Query("SELECT COUNT(*) FROM messages")
    suspend fun countAll(): Int

    @Query("DELETE FROM messages WHERE id NOT IN (SELECT id FROM messages ORDER BY timestamp DESC, id DESC LIMIT :keepCount)")
    suspend fun deleteOlderThanKeepLatest(keepCount: Int): Int

    @Query("DELETE FROM messages")
    suspend fun clearAll()
}

@Dao
interface ReplyLineDao {
    @Query("SELECT COUNT(*) FROM reply_lines")
    suspend fun countAll(): Int

    @Query("SELECT COUNT(*) FROM reply_lines")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT * FROM reply_lines ORDER BY isBuiltin DESC, shardName ASC, id ASC")
    suspend fun getAll(): List<ReplyLineEntity>

    @Query("SELECT * FROM reply_lines WHERE isBuiltin = 0 ORDER BY shardName ASC, id ASC")
    suspend fun getImportedOnly(): List<ReplyLineEntity>

    @Query("SELECT normalizedHash FROM reply_lines")
    suspend fun getAllHashes(): List<String>

    @Query(
        "SELECT shardName, COUNT(*) as count, MAX(CASE WHEN isBuiltin = 1 THEN 1 ELSE 0 END) as isBuiltin " +
            "FROM reply_lines GROUP BY shardName ORDER BY isBuiltin DESC, shardName ASC"
    )
    fun observeShardSummaries(): Flow<List<ShardCountRow>>

    @Query("SELECT category, COUNT(*) as count FROM reply_lines GROUP BY category ORDER BY count DESC")
    fun observeCategoryCounts(): Flow<List<CategoryCountRow>>

    @Query("SELECT language, COUNT(*) as count FROM reply_lines GROUP BY language ORDER BY count DESC")
    fun observeLanguageCounts(): Flow<List<LanguageCountRow>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoreBatch(lines: List<ReplyLineEntity>): List<Long>

    @Query("DELETE FROM reply_lines WHERE shardName = :shardName AND isBuiltin = 0")
    suspend fun deleteImportedShard(shardName: String): Int

    @Query("DELETE FROM reply_lines WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>): Int

    @Query("UPDATE reply_lines SET shardName = :targetShard WHERE shardName IN (:sourceShards) AND isBuiltin = 0")
    suspend fun reassignImportedShards(targetShard: String, sourceShards: List<String>): Int

    @Query("DELETE FROM reply_lines WHERE isBuiltin = 0")
    suspend fun deleteImportedAll(): Int

    @Query("DELETE FROM reply_lines WHERE isBuiltin = 1")
    suspend fun deleteBuiltin()
}

@Dao
interface ReplyHistoryDao {
    @Query("SELECT lineHash FROM reply_history ORDER BY timestamp DESC, id DESC LIMIT :limit")
    suspend fun getRecentHashes(limit: Int): List<String>

    @Query("SELECT COUNT(*) FROM reply_history")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ReplyHistoryEntity)

    @Query(
        "DELETE FROM reply_history WHERE id NOT IN " +
            "(SELECT id FROM reply_history ORDER BY timestamp DESC, id DESC LIMIT :keepCount)"
    )
    suspend fun trimTo(keepCount: Int)

    @Query("DELETE FROM reply_history")
    suspend fun clearAll()
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memory_slots WHERE id = 1")
    fun observe(): Flow<MemorySlotEntity?>

    @Query("SELECT * FROM memory_slots WHERE id = 1")
    suspend fun get(): MemorySlotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MemorySlotEntity)

    @Query("DELETE FROM memory_slots")
    suspend fun clear()
}

@Dao
interface ChatStateDao {
    @Query("SELECT * FROM chat_state WHERE id = 1")
    fun observe(): Flow<ChatStateEntity?>

    @Query("SELECT * FROM chat_state WHERE id = 1")
    suspend fun get(): ChatStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ChatStateEntity)

    @Query("DELETE FROM chat_state")
    suspend fun clearAll()
}

@Dao
interface UnmatchedPhraseDao {
    @Query("SELECT * FROM unmatched_phrases ORDER BY hitCount DESC, lastSeenMs DESC")
    fun observeAll(): Flow<List<UnmatchedPhraseEntity>>

    @Query("SELECT * FROM unmatched_phrases ORDER BY hitCount DESC, lastSeenMs DESC")
    suspend fun getAll(): List<UnmatchedPhraseEntity>

    @Query("SELECT * FROM unmatched_phrases WHERE normalized = :normalized LIMIT 1")
    suspend fun findByNormalized(normalized: String): UnmatchedPhraseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: UnmatchedPhraseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBatch(entities: List<UnmatchedPhraseEntity>)

    @Query("DELETE FROM unmatched_phrases WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM unmatched_phrases")
    suspend fun clearAll()
}
