package io.github.brnocorreia.dontcallme

// DDD e número são opcionais no fim porque o mesmo padrão atende a prefixos incompletos.
// Nenhum DDD tem zero e nenhum número local começa com 0 ou 1.
private const val NATIONAL = """([1-9]{2}(?:[2-9]\d{0,8})?)"""
private val trunkNumber = Regex("0$NATIONAL")
private val carrierNumber = Regex("""0\d{2}$NATIONAL""")

private val countryCodeWithoutPlus = Regex("""55([1-9]{2}[2-9]\d{7,8})""")
private val serviceWithoutZero = Regex("""(?:[3589]00|303)\d{6,7}""")

/**
 * Reduz as formas de escrever um número brasileiro ao número nacional: DDD e número, sem zero.
 *
 * Números como 0800 mantêm o zero. Números curtos e de outros países só perdem a pontuação.
 */
fun normalizeNumber(raw: String): String {
    val number = raw.filterNot(::isSeparator)
    val withoutCountry = when {
        number.startsWith("+55") -> restoreServiceZero(number.drop(3))
        number.startsWith("0055") -> restoreServiceZero(number.drop(4))
        else -> countryCodeWithoutPlus.matchEntire(number)?.groupValues?.get(1) ?: number
    }
    // Um prefixo como 01521* serve às duas leituras; sem o número completo, vale a do DDD.
    val national = trunkNumber.matchEntire(withoutCountry) ?: carrierNumber.matchEntire(withoutCountry)
    return national?.groupValues?.get(1) ?: withoutCountry
}

/** Com +55, o 0800 pode chegar sem o zero. Não há ambiguidade: não existe DDD 80, 30, 50 ou 90. */
private fun restoreServiceZero(number: String): String =
    if (serviceWithoutZero.matches(number)) "0$number" else number

private fun isSeparator(char: Char): Boolean =
    char.isWhitespace() ||
        char in "()." ||
        char.category == CharCategory.DASH_PUNCTUATION ||
        // Marcas invisíveis que vêm junto ao copiar um número de outro app.
        char.category == CharCategory.FORMAT

private val areaAndNumber = Regex("""([1-9]{2})(9\d{4}|[2-9]\d{3})(\d{4})""")
private val serviceNumber = Regex("""(0\d{3})(\d{3})(\d{3,4})""")
private val nationwideNumber = Regex("""([34]00\d)(\d{4})""")

// Os mesmos formatos, ainda incompletos.
private val partialService = Regex("""0(?:[3589]00|303)\d{0,7}""")
private val partialNationwide = Regex("""[34]00\d{0,5}""")
private val partialAreaAndNumber = Regex("""[1-9]{2}[2-9]\d{0,8}""")

/** DDD de um número brasileiro completo e normalizado, ou nulo. */
fun areaCode(number: String): String? = areaAndNumber.matchEntire(number)?.groupValues?.get(1)

enum class NumberKind { Mobile, Landline, TollFree, Telemarketing, Foreign }

/** O que dá para saber só pelos dígitos de um número normalizado, ou nulo se não houver regra para ele. */
fun numberKind(number: String): NumberKind? = when {
    number.startsWith("+") -> NumberKind.Foreign
    number.startsWith("0800") -> NumberKind.TollFree
    // Prefixo que a Anatel criou para telemarketing.
    number.startsWith("0303") -> NumberKind.Telemarketing
    areaCode(number) == null -> null
    // Fixos começam de 2 a 5.
    number[2] in '2'..'5' -> NumberKind.Landline
    else -> NumberKind.Mobile
}

/** Estado de um DDD, ou nulo se ele não existir. O 61 também atende cidades de Goiás vizinhas ao DF. */
fun stateOf(areaCode: String): String? = when (areaCode.toIntOrNull()) {
    in 11..19 -> "São Paulo"
    21, 22, 24 -> "Rio de Janeiro"
    27, 28 -> "Espírito Santo"
    in 31..35, 37, 38 -> "Minas Gerais"
    in 41..46 -> "Paraná"
    in 47..49 -> "Santa Catarina"
    51, 53, 54, 55 -> "Rio Grande do Sul"
    61 -> "Distrito Federal"
    62, 64 -> "Goiás"
    63 -> "Tocantins"
    65, 66 -> "Mato Grosso"
    67 -> "Mato Grosso do Sul"
    68 -> "Acre"
    69 -> "Rondônia"
    71, 73, 74, 75, 77 -> "Bahia"
    79 -> "Sergipe"
    81, 87 -> "Pernambuco"
    82 -> "Alagoas"
    83 -> "Paraíba"
    84 -> "Rio Grande do Norte"
    85, 88 -> "Ceará"
    86, 89 -> "Piauí"
    91, 93, 94 -> "Pará"
    92, 97 -> "Amazonas"
    95 -> "Roraima"
    96 -> "Amapá"
    98, 99 -> "Maranhão"
    else -> null
}

/** Pontuação para exibir um número ou prefixo já normalizado. Sem formato conhecido, não muda nada. */
fun formatNumber(number: String): String {
    if (number.endsWith('*')) {
        val formatted = StringBuilder(number.dropLast(1))
        numberSeparators(number).asReversed().forEach { (index, separator) -> formatted.insert(index, separator) }
        return formatted.toString()
    }
    areaAndNumber.matchEntire(number)?.destructured?.let { (area, start, end) -> return "($area) $start-$end" }
    serviceNumber.matchEntire(number)?.destructured?.let { (code, start, end) -> return "$code $start $end" }
    nationwideNumber.matchEntire(number)?.destructured?.let { (start, end) -> return "$start-$end" }
    return number
}

/**
 * Pontuação de um número ou prefixo ainda em digitação: o que inserir e em que posição de [number],
 * em ordem. Vazio se não houver formato conhecido.
 */
fun numberSeparators(number: String): List<Pair<Int, String>> {
    val digits = number.removeSuffix("*")
    val isPrefix = digits.length < number.length
    val separators = when {
        partialService.matches(digits) -> listOf(4 to " ", 7 to " ")
        partialNationwide.matches(digits) -> listOf(4 to "-")
        // Com 3 dígitos, pode ser um número curto, como 188.
        partialAreaAndNumber.matches(digits) && (isPrefix || digits.length > 3) ->
            listOf(0 to "(", 2 to ") ", (if (digits[2] == '9') 7 else 6) to "-")
        else -> emptyList()
    }
    return separators.filter { (index, _) -> index < digits.length }
}

/**
 * Tira do texto digitado ou colado a pontuação, as letras e o código do Brasil.
 *
 * O `+` e o `*` ficam mesmo fora do lugar, para o erro aparecer ao salvar.
 */
fun cleanNumberInput(input: String): String {
    val kept = input.filter { it in '0'..'9' || it == '+' || it == '*' }
    val number = kept.removeSuffix("*")
    val hasCountryCode =
        number.startsWith("+55") || number.startsWith("0055") || countryCodeWithoutPlus.matches(number)
    return if (hasCountryCode) normalizeNumber(number) + kept.drop(number.length) else kept
}
