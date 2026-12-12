package io.github.brnocorreia.dontcallme.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Uma ligação bloqueada. [number] já normalizado, ou nulo se oculto. [blockedAt] em milissegundos desde 1970. */
@Entity(tableName = "blocked_calls")
data class BlockedCall(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val number: String?,
    val blockedAt: Long,
)
