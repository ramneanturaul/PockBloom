package com.pockbloom.app.core.util

import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.SupportedCurrency
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

/** FINANCIAL_RULES R1.7. */
class MoneyFormatterTest {

    @Test fun `formats with two decimals and currency code`() =
        assertEquals("1,250.00 RON", MoneyFormatter.format(Money(125_000), SupportedCurrency.RON, Locale.US))

    @Test fun `formats smallest unit exactly`() =
        assertEquals("0.01 EUR", MoneyFormatter.format(Money(1), SupportedCurrency.EUR, Locale.US))

    @Test fun `formats maximum amount exactly`() =
        assertEquals("1,000,000.00 USD", MoneyFormatter.format(Money.MAX_SINGLE_AMOUNT, SupportedCurrency.USD, Locale.US))

    @Test fun `formats negative amounts`() =
        assertEquals("-12.50", MoneyFormatter.formatNumber(Money(-1250), Locale.US))

    @Test fun `uses locale separators`() =
        assertEquals("1.250,00", MoneyFormatter.formatNumber(Money(125_000), Locale.forLanguageTag("ro-RO")))
}
