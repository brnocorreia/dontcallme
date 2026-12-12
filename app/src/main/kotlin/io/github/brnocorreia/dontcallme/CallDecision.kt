package io.github.brnocorreia.dontcallme

import io.github.brnocorreia.dontcallme.data.OutgoingCall
import java.time.Instant

sealed interface CallDecision {
    data class Allow(val reason: AllowReason) : CallDecision
    data class Block(val reason: BlockReason) : CallDecision
}

enum class AllowReason { Emergency, AllowedNumber, Paused, OffHours, Return }

enum class BlockReason { UnknownNumber, HiddenNumber }

/**
 * Decide o que fazer com uma ligação recebida. [number] é nulo quando o número é oculto.
 *
 * Contatos não chegam aqui: o Android os deixa tocar sem consultar o app (ADR 0002).
 */
fun decideCall(
    number: String?,
    allowed: List<AllowedPattern>,
    blocking: Blocking,
    outgoing: List<OutgoingCall>,
    returnWindow: ReturnWindow,
    now: Instant,
): CallDecision {
    val normalized = number?.takeUnless { it.isBlank() }?.let(::normalizeNumber)
    return when {
        normalized != null && isEmergencyNumber(normalized) -> CallDecision.Allow(AllowReason.Emergency)
        normalized != null && allowed.any { it.matches(normalized) } ->
            CallDecision.Allow(AllowReason.AllowedNumber)
        blocking is Blocking.Paused -> CallDecision.Allow(AllowReason.Paused)
        blocking is Blocking.OffHours -> CallDecision.Allow(AllowReason.OffHours)
        normalized == null -> CallDecision.Block(BlockReason.HiddenNumber)
        isReturn(normalized, outgoing, returnWindow, now) -> CallDecision.Allow(AllowReason.Return)
        else -> CallDecision.Block(BlockReason.UnknownNumber)
    }
}
