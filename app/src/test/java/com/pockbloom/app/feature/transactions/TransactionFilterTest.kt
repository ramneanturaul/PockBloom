package com.pockbloom.app.feature.transactions

import com.pockbloom.app.domain.model.TransactionType.EXPENSE
import com.pockbloom.app.domain.model.TransactionType.INCOME
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.MoneyInput
import com.pockbloom.app.testing.transaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Transaction list filters (MASTER_PROMPT feature C), including month and year transitions. */
class TransactionFilterTest {

    private val today = LocalDate.of(2026, 1, 15)

    @Test fun `this month and last month work across a year boundary`() {
        val dec = transaction("dec", EXPENSE, 100, LocalDate.of(2025, 12, 31))
        val jan = transaction("jan", EXPENSE, 100, LocalDate.of(2026, 1, 1))
        assertTrue(TransactionFilter(period = PeriodFilter.THIS_MONTH).matches(jan, today))
        assertFalse(TransactionFilter(period = PeriodFilter.THIS_MONTH).matches(dec, today))
        assertTrue(TransactionFilter(period = PeriodFilter.LAST_MONTH).matches(dec, today))
        assertFalse(TransactionFilter(period = PeriodFilter.THIS_YEAR).matches(dec, today))
        assertTrue(TransactionFilter(period = PeriodFilter.ALL_TIME).matches(dec, today))
    }

    @Test fun `type and category filters combine`() {
        val t = transaction("x", INCOME, 100, today, categoryId = 7)
        assertTrue(TransactionFilter(type = INCOME, categoryId = 7).matches(t, today))
        assertFalse(TransactionFilter(type = EXPENSE).matches(t, today))
        assertFalse(TransactionFilter(categoryId = 8).matches(t, today))
    }

    @Test fun `amounts go back into the form without losing precision`() {
        assertEquals("12.50", MoneyInput.toInputText(Money(1_250)))
        assertEquals("0.05", MoneyInput.toInputText(Money(5)))
        assertEquals("1000000.00", MoneyInput.toInputText(Money.MAX_SINGLE_AMOUNT))
    }
}
