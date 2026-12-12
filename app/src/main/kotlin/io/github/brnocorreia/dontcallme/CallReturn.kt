package io.github.brnocorreia.dontcallme

import io.github.brnocorreia.dontcallme.data.OutgoingCall
import java.time.Duration
import java.time.Instant

/** Registros de ligações feitas são apagados depois deste prazo. */
val OUTGOING_CALL_RETENTION: Duration = Duration.ofDays(30)

/** Por quanto tempo um número para o qual o usuário ligou pode retornar. */
enum class ReturnWindow(val days: Int) {
    OneDay(1),
    SevenDays(7),
    ThirtyDays(30),
    Off(0),
    ;

    companion object {
        val Default = SevenDays

        fun fromDays(days: Int): ReturnWindow = entries.find { it.days == days } ?: Default
    }
}

/** [number] precisa estar normalizado. */
fun isReturn(
    number: String,
    outgoing: List<OutgoingCall>,
    window: ReturnWindow,
    now: Instant,
): Boolean {
    val since = now.minus(Duration.ofDays(window.days.toLong())).toEpochMilli()
    return window != ReturnWindow.Off &&
        outgoing.any { it.calledAt > since && isSameNumber(number, it.number) }
}

private val withoutAreaCode = Regex("""[2-9]\d{7}|9\d{8}""")
private val withAreaCode = Regex("""[1-9]{2}(?:[2-9]\d{7}|9\d{8})""")

/** Dentro da própria cidade dá para ligar sem o DDD, mas o retorno chega com ele. */
private fun isSameNumber(received: String, called: String): Boolean =
    received == called ||
        withoutAreaCode.matches(called) && withAreaCode.matches(received) && received.drop(2) == called
