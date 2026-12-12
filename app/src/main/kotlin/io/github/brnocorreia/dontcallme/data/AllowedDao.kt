package io.github.brnocorreia.dontcallme.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AllowedDao {
    @Query("SELECT * FROM allowed ORDER BY COALESCE(nickname, pattern) COLLATE LOCALIZED, pattern")
    fun observeAll(): Flow<List<AllowedEntry>>

    @Query("SELECT pattern FROM allowed")
    suspend fun patterns(): List<String>

    /** Devolve -1 se o número já estiver na lista. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entry: AllowedEntry): Long

    /** Devolve 0 se outra entrada já tiver o mesmo número. */
    @Update(onConflict = OnConflictStrategy.IGNORE)
    suspend fun update(entry: AllowedEntry): Int

    @Delete
    suspend fun delete(entry: AllowedEntry)
}
