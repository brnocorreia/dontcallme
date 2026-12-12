package io.github.brnocorreia.dontcallme.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Última ligação do usuário para [number], já normalizado. [calledAt] em milissegundos desde 1970. */
@Entity(tableName = "outgoing_calls")
data class OutgoingCall(
    @PrimaryKey val number: String,
    val calledAt: Long,
)
