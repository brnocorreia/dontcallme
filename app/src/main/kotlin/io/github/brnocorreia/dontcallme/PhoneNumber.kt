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
private val areaPrefix = Regex("""([1-9]{2})([2-9]\d*)""")

/** DDD de um número brasileiro completo e normalizado, ou nulo. */
fun areaCode(number: String): String? = areaAndNumber.matchEntire(number)?.groupValues?.get(1)

/** Pontuação para exibir um número ou prefixo já normalizado. Sem formato conhecido, não muda nada. */
fun formatNumber(number: String): String {
    if (number.endsWith('*')) {
        val prefix = number.dropLast(1)
        return areaPrefix.matchEntire(prefix)?.destructured?.let { (area, rest) -> "($area) $rest" } ?: prefix
    }
    areaAndNumber.matchEntire(number)?.destructured?.let { (area, start, end) -> return "($area) $start-$end" }
    serviceNumber.matchEntire(number)?.destructured?.let { (code, start, end) -> return "$code $start $end" }
    nationwideNumber.matchEntire(number)?.destructured?.let { (start, end) -> return "$start-$end" }
    return number
}
