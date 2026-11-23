package com.pockbloom.app.domain.money

import org.junit.Assert.assertEquals
import org.junit.Test

/** FINANCIAL_RULES R1.4–R1.6. */
class MoneyParserTest {

    private fun valid(input: String): Long =
        (MoneyParser.parse(input) as? AmountParseResult.Valid)?.money?.minor
            ?: error("Expected '$input' to be valid but got ${MoneyParser.parse(input)}")

    private fun rejection(input: String): AmountError =
        (MoneyParser.parse(input) as? AmountParseResult.Invalid)?.error
            ?: error("Expected '$input' to be invalid but got ${MoneyParser.parse(input)}")

    @Test fun `whole number`() = assertEquals(1200L, valid("12"))
    @Test fun `one decimal with dot`() = assertEquals(1250L, valid("12.5"))
    @Test fun `two decimals with comma`() = assertEquals(1250L, valid("12,50"))
    @Test fun `smallest amount`() = assertEquals(1L, valid("0.01"))
    @Test fun `leading separator`() = assertEquals(50L, valid(".5"))
    @Test fun `trailing separator`() = assertEquals(1200L, valid("12."))
    @Test fun `leading zeros`() = assertEquals(705L, valid("0007.05"))
    @Test fun `surrounding spaces are ignored`() = assertEquals(1200L, valid("  12 "))
    @Test fun `maximum amount accepted`() = assertEquals(100_000_000L, valid("1000000.00"))

    @Test fun `empty`() = assertEquals(AmountError.EMPTY, rejection(""))
    @Test fun `only spaces`() = assertEquals(AmountError.EMPTY, rejection("   "))
    @Test fun `zero`() = assertEquals(AmountError.NOT_POSITIVE, rejection("0"))
    @Test fun `zero with decimals`() = assertEquals(AmountError.NOT_POSITIVE, rejection("0.00"))
    @Test fun `negative`() = assertEquals(AmountError.INVALID_FORMAT, rejection("-1"))
    @Test fun `plus sign`() = assertEquals(AmountError.INVALID_FORMAT, rejection("+1"))
    @Test fun `three decimals`() = assertEquals(AmountError.TOO_MANY_DECIMALS, rejection("12.505"))
    @Test fun `just above maximum`() = assertEquals(AmountError.TOO_LARGE, rejection("1000000.01"))
    @Test fun `huge number does not overflow`() = assertEquals(AmountError.TOO_LARGE, rejection("99999999999999999999999"))
    @Test fun `letters`() = assertEquals(AmountError.INVALID_FORMAT, rejection("abc"))
    @Test fun `two separators`() = assertEquals(AmountError.INVALID_FORMAT, rejection("1.2.3"))
    @Test fun `grouping separator`() = assertEquals(AmountError.INVALID_FORMAT, rejection("1,000.00"))
    @Test fun `internal space`() = assertEquals(AmountError.INVALID_FORMAT, rejection("1 000"))
    @Test fun `separator only`() = assertEquals(AmountError.INVALID_FORMAT, rejection("."))
    @Test fun `scientific notation`() = assertEquals(AmountError.INVALID_FORMAT, rejection("1e3"))
}
