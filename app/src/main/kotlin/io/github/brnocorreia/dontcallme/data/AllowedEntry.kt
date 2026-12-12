package io.github.brnocorreia.dontcallme.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.brnocorreia.dontcallme.AllowedPattern

/** Um liberado. [pattern] guarda o valor de [AllowedPattern]; o índice único impede duplicatas. */
@Entity(tableName = "allowed", indices = [Index("pattern", unique = true)])
data class AllowedEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pattern: String,
    val nickname: String?,
)
