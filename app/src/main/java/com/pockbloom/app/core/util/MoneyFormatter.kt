package com.pockbloom.app.core.util

import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.SupportedCurrency
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

/**
 * Formats exact money values for display, e.g. `1,250.00 RON` (FINANCIAL_RULES R1.7).
 *
 * The value is converted with [BigDecimal.valueOf] from the unscaled minor units, which is exact.
 * No floating point is involved and nothing is rounded.
 */
object MoneyFormatter {

    fun format(money: Money, currency: SupportedCurrency, locale: Locale = Locale.getDefault()): String =
        format(money, currency.code, locale)

    /** For records whose currency code is stored as text (R11.2). */
    fun format(money: Money, currencyCode: String, locale: Locale = Locale.getDefault()): String =
        "${formatNumber(money, locale)} $currencyCode"

    fun formatNumber(money: Money, locale: Locale = Locale.getDefault()): String {
        val format = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = Money.FRACTION_DIGITS
            maximumFractionDigits = Money.FRACTION_DIGITS
            isGroupingUsed = true
        }
        return format.format(BigDecimal.valueOf(money.minor, Money.FRACTION_DIGITS))
    }
}
