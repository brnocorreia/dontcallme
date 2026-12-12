package io.github.brnocorreia.dontcallme.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockedCallDao {
    @Query("SELECT * FROM blocked_calls ORDER BY blockedAt DESC, id DESC")
    fun observeAll(): Flow<List<BlockedCall>>

    @Insert
    suspend fun insert(call: BlockedCall)

    @Query("DELETE FROM blocked_calls WHERE blockedAt < :limit")
    suspend fun deleteBefore(limit: Long)
}
