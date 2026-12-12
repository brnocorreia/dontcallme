package io.github.brnocorreia.dontcallme

import java.time.Instant

sealed interface CallDecision {
    data class Allow(val reason: AllowReason) : CallDecision
    data class Block(val reason: BlockReason) : CallDecision
}

enum class AllowReason { AllowedNumber, Paused }

enum class BlockReason { UnknownNumber, HiddenNumber }

/**
 * Decide o que fazer com uma ligação recebida. [number] é nulo quando o número é oculto.
 *
 * Contatos não chegam aqui: o Android os deixa tocar sem consultar o app (ADR 0002).
 */
fun decideCall(
    number: String?,
    allowed: List<AllowedPattern>,
    pausedUntil: Instant?,
    now: Instant,
): CallDecision {
    val normalized = number?.takeUnless { it.isBlank() }?.let(::normalizeNumber)
    return when {
        normalized != null && allowed.any { it.matches(normalized) } ->
            CallDecision.Allow(AllowReason.AllowedNumber)
        isPaused(pausedUntil, now) -> CallDecision.Allow(AllowReason.Paused)
        normalized == null -> CallDecision.Block(BlockReason.HiddenNumber)
        else -> CallDecision.Block(BlockReason.UnknownNumber)
    }
}
