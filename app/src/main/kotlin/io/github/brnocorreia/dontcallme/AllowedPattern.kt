package io.github.brnocorreia.dontcallme

/** Número exato ou prefixo já normalizado. Prefixos terminam com `*`. */
@JvmInline
value class AllowedPattern private constructor(val value: String) {

    val isPrefix: Boolean get() = value.endsWith(PREFIX_MARK)

    /** [number] precisa estar normalizado. */
    fun matches(number: String): Boolean =
        if (isPrefix) {
            number.startsWith(value.dropLast(1))
        } else {
            number == value
        }

    sealed interface ParseResult {
        data class Valid(val pattern: AllowedPattern) : ParseResult
        data class Invalid(val error: Error) : ParseResult
    }

    enum class Error {
        Empty,
        InvalidCharacters,
        EmptyPrefix,
        MissingAreaCode,
        MissingCountryCode,
        InvalidNumber,
    }

    companion object {
        private const val PREFIX_MARK = '*'

        private val dialable = Regex("""\+?\d*""")
        private val receivedNumber = Regex("""\+?\d+""")
        private val servicePrefixes = listOf("0300", "0303", "0500", "0800", "0900")

        private val completeNumbers = listOf(
            Regex("""[1-9]{2}(?:[2-9]\d{7}|9\d{8})"""), // DDD e número
            Regex("""0(?:[3589]00|303)\d{6,7}"""),
            Regex("""[34]00\d{5}"""), // 3003, 4004 e similares, que não têm DDD
            Regex("""[1-9]\d{2,5}"""), // números curtos
            Regex("""\+[1-9]\d{6,14}"""), // outros países
        )
        private val withoutAreaCode = Regex("""[2-9]\d{7}|9\d{8}""")

        /** Valor já validado, lido do banco. */
        fun fromStored(value: String) = AllowedPattern(value)

        /**
         * Número de uma ligação recebida, já normalizado. Dispensa as regras de [parse], feitas para
         * erros de digitação: se a ligação chegou assim, a próxima também chega.
         *
         * Nulo se houver outros caracteres. Um `*` no fim, por exemplo, viraria um prefixo.
         */
        fun fromReceived(number: String): AllowedPattern? =
            if (receivedNumber.matches(number)) AllowedPattern(number) else null

        fun parse(input: String): ParseResult {
            val isPrefix = input.trimEnd().endsWith(PREFIX_MARK)
            val number = normalizeNumber(if (isPrefix) input.trimEnd().dropLast(1) else input)
            val error = if (isPrefix) prefixError(number) else numberError(number)
            return if (error == null) {
                ParseResult.Valid(AllowedPattern(if (isPrefix) "$number$PREFIX_MARK" else number))
            } else {
                ParseResult.Invalid(error)
            }
        }

        private fun numberError(number: String): Error? = when {
            number.isEmpty() -> Error.Empty
            !dialable.matches(number) -> Error.InvalidCharacters
            completeNumbers.any { it.matches(number) } -> null
            withoutAreaCode.matches(number) -> Error.MissingAreaCode
            number.startsWith("00") -> Error.MissingCountryCode
            else -> Error.InvalidNumber
        }

        /** Recusa prefixos que nunca corresponderiam a um número normalizado. */
        private fun prefixError(number: String): Error? = when {
            number.isEmpty() || number == "+" -> Error.EmptyPrefix
            !dialable.matches(number) -> Error.InvalidCharacters
            number.startsWith("00") -> Error.MissingCountryCode
            number.startsWith("+") -> Error.InvalidNumber.takeIf { number[1] == '0' || number.length > 16 }
            number.length > 11 -> Error.InvalidNumber
            number.startsWith("0") ->
                Error.InvalidNumber.takeIf {
                    servicePrefixes.none { it.startsWith(number) || number.startsWith(it) }
                }
            else -> null
        }
    }
}
