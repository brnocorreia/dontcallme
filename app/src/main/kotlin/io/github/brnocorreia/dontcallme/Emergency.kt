package io.github.brnocorreia.dontcallme

import java.time.Duration

private val emergencyNumbers = setOf("190", "192", "193")

/** Depois de uma ligação para a emergência, o retorno pode vir de outro número. */
val EMERGENCY_PAUSE: Duration = Duration.ofHours(2)

/** [number] precisa estar normalizado. */
fun isEmergencyNumber(number: String): Boolean = number in emergencyNumbers
