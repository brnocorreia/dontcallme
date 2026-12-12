package io.github.brnocorreia.dontcallme

sealed interface CallDecision {
    data class Allow(val reason: AllowReason) : CallDecision
    data class Block(val reason: BlockReason) : CallDecision
}

enum class AllowReason { AllowedNumber }

enum class BlockReason { UnknownNumber, HiddenNumber }

/**
 * Decide o que fazer com uma ligação recebida. [number] é nulo quando o número é oculto.
 *
 * Contatos não chegam aqui: o Android os deixa tocar sem consultar o app (ADR 0002).
 */
fun decideCall(number: String?, allowed: List<AllowedPattern>): CallDecision {
    if (number.isNullOrBlank()) return CallDecision.Block(BlockReason.HiddenNumber)

    val normalized = normalizeNumber(number)
    return if (allowed.any { it.matches(normalized) }) {
        CallDecision.Allow(AllowReason.AllowedNumber)
    } else {
        CallDecision.Block(BlockReason.UnknownNumber)
    }
}
