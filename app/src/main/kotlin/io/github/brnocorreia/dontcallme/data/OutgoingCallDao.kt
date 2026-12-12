package io.github.brnocorreia.dontcallme.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface OutgoingCallDao {
    @Query("SELECT * FROM outgoing_calls")
    suspend fun all(): List<OutgoingCall>

    @Upsert
    suspend fun save(call: OutgoingCall)

    @Query("DELETE FROM outgoing_calls WHERE calledAt < :limit")
    suspend fun deleteBefore(limit: Long)
}
