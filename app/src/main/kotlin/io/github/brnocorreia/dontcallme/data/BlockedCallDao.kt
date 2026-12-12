package io.github.brnocorreia.dontcallme.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockedCallDao {
    @Query("SELECT * FROM blocked_calls ORDER BY blockedAt DESC, id DESC")
    fun observeAll(): Flow<List<BlockedCall>>

    @Query("SELECT * FROM blocked_calls WHERE name IS NULL AND city IS NULL")
    suspend fun withoutCaller(): List<BlockedCall>

    @Query("UPDATE blocked_calls SET name = :name, city = :city WHERE id = :id")
    suspend fun setCaller(id: Long, name: String?, city: String?)

    /** Devolve o id gravado. */
    @Insert
    suspend fun insert(call: BlockedCall): Long

    @Delete
    suspend fun delete(call: BlockedCall)

    @Query("DELETE FROM blocked_calls WHERE blockedAt < :limit")
    suspend fun deleteBefore(limit: Long)
}
