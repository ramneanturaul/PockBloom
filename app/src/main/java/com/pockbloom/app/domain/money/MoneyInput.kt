package com.pockbloom.app.domain.money

/** Turns an exact amount back into text the amount field accepts, e.g. 1250 → "12.50" (R1.6). */
object MoneyInput {
    fun toInputText(money: Money): String {
        val minor = money.minor
        require(minor >= 0) { "Only positive amounts are edited" }
        val major = minor / Money.MINOR_UNITS_PER_MAJOR
        val fraction = (minor % Money.MINOR_UNITS_PER_MAJOR).toString().padStart(Money.FRACTION_DIGITS, '0')
        return "$major.$fraction"
    }
}
