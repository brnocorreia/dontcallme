package io.github.brnocorreia.dontcallme.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Uma ligação bloqueada. [number] já normalizado, ou nulo se oculto. [blockedAt] em milissegundos desde 1970.
 *
 * [verified] diz se a operadora confirmou que a ligação vem mesmo de [number]. Nulo se ela não informou.
 * [name] e [city] vêm do registro de chamadas do Android, quando o usuário permite e eles existem.
 */
@Entity(tableName = "blocked_calls")
data class BlockedCall(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val number: String?,
    val blockedAt: Long,
    val verified: Boolean? = null,
    val name: String? = null,
    val city: String? = null,
)
