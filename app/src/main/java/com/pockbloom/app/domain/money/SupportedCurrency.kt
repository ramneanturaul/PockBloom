package com.pockbloom.app.domain.money

/**
 * Currencies supported in V1. All use 2 minor digits (FINANCIAL_RULES R1.3).
 * RON is the default (R11.1).
 */
enum class SupportedCurrency(val code: String) {
    RON("RON"),
    EUR("EUR"),
    USD("USD"),
    GBP("GBP");

    companion object {
        val DEFAULT = RON

        fun fromCode(code: String): SupportedCurrency? = entries.firstOrNull { it.code == code }
    }
}
