package io.github.brnocorreia.dontcallme

sealed interface CallDecision {
    data class Block(val reason: BlockReason) : CallDecision
}

enum class BlockReason { UnknownNumber, HiddenNumber }

/**
 * Decide o que fazer com uma ligação recebida. [number] é nulo quando o número é oculto.
 *
 * Contatos não chegam aqui: o Android os deixa tocar sem consultar o app (ADR 0002).
 */
fun decideCall(number: String?): CallDecision =
    CallDecision.Block(
        if (number.isNullOrBlank()) BlockReason.HiddenNumber else BlockReason.UnknownNumber,
    )
