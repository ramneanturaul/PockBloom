package com.pockbloom.app.domain.money

/** Why an amount typed by the user was rejected (FINANCIAL_RULES R1.4–R1.6). */
enum class AmountError {
    EMPTY,
    INVALID_FORMAT,
    TOO_MANY_DECIMALS,
    NOT_POSITIVE,
    TOO_LARGE,
}

sealed interface AmountParseResult {
    data class Valid(val money: Money) : AmountParseResult
    data class Invalid(val error: AmountError) : AmountParseResult
}

/**
 * Parses user input such as `12`, `12.5`, `12,50`, `.5` into exact minor units.
 *
 * Parsing works on the characters directly; it never goes through `toDouble()` (R1.6).
 * Leading and trailing spaces are ignored. Signs, grouping separators, internal spaces
 * and more than 2 decimals are rejected. Zero and amounts above [Money.MAX_SINGLE_AMOUNT]
 * are rejected.
 */
object MoneyParser {

    // Enough digits to exceed the maximum without risking Long overflow while parsing.
    private const val MAX_INTEGER_DIGITS = 12

    fun parse(input: String): AmountParseResult {
        val text = input.trim()
        if (text.isEmpty()) return invalid(AmountError.EMPTY)

        val separatorIndexes = text.indices.filter { text[it] == '.' || text[it] == ',' }
        if (separatorIndexes.size > 1) return invalid(AmountError.INVALID_FORMAT)

        val integerPart: String
        val fractionPart: String
        if (separatorIndexes.isEmpty()) {
            integerPart = text
            fractionPart = ""
        } else {
            val sep = separatorIndexes.single()
            integerPart = text.substring(0, sep)
            fractionPart = text.substring(sep + 1)
        }

        if (integerPart.isEmpty() && fractionPart.isEmpty()) return invalid(AmountError.INVALID_FORMAT)
        if (!integerPart.all { it in '0'..'9' } || !fractionPart.all { it in '0'..'9' }) {
            return invalid(AmountError.INVALID_FORMAT)
        }
        if (fractionPart.length > Money.FRACTION_DIGITS) return invalid(AmountError.TOO_MANY_DECIMALS)

        val significantInteger = integerPart.trimStart('0')
        if (significantInteger.length > MAX_INTEGER_DIGITS) return invalid(AmountError.TOO_LARGE)

        val major = if (significantInteger.isEmpty()) 0L else significantInteger.toLong()
        val minorPart = fractionPart.padEnd(Money.FRACTION_DIGITS, '0').toLong()
        val minor = major * Money.MINOR_UNITS_PER_MAJOR + minorPart

        return when {
            minor <= 0L -> invalid(AmountError.NOT_POSITIVE)
            minor > Money.MAX_SINGLE_AMOUNT.minor -> invalid(AmountError.TOO_LARGE)
            else -> AmountParseResult.Valid(Money(minor))
        }
    }

    private fun invalid(error: AmountError) = AmountParseResult.Invalid(error)
}
