package com.pockbloom.app.domain.validation

import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** FINANCIAL_RULES R7.1. */
class GoalValidatorTest {

    private val today = LocalDate.of(2026, 11, 12)
    private fun v(title: String = "Headphones", target: String = "200", date: LocalDate? = null, previous: LocalDate? = null) =
        GoalValidator.validate(GoalInput(title, target, date), today, previous)

    @Test fun `R7_1 a valid goal`() {
        val result = v()
        assertTrue(result.isValid)
        assertEquals(Money(20_000), result.target)
    }

    @Test fun `R7_1 title is 1 to 40 characters after trimming`() {
        assertEquals(GoalTitleError.EMPTY, v(title = "   ").titleError)
        assertNull(v(title = "x".repeat(40)).titleError)
        assertEquals(GoalTitleError.TOO_LONG, v(title = "x".repeat(41)).titleError)
        assertNull(v(title = "  ${"x".repeat(40)}  ").titleError)
    }

    @Test fun `R7_1 target follows the R1 amount rules`() {
        assertEquals(AmountError.EMPTY, v(target = "").targetError)
        assertEquals(AmountError.NOT_POSITIVE, v(target = "0").targetError)
        assertEquals(AmountError.TOO_LARGE, v(target = "1000000.01").targetError)
        assertEquals(AmountError.TOO_MANY_DECIMALS, v(target = "1.234").targetError)
    }

    @Test fun `R7_1 the target date is optional and today or later`() {
        assertNull(v(date = null).dateError)
        assertNull(v(date = today).dateError)
        assertNull(v(date = today.plusYears(3)).dateError)
        assertEquals(GoalDateError.IN_PAST, v(date = today.minusDays(1)).dateError)
    }

    @Test fun `R7_1 editing keeps an existing date that is now in the past`() {
        val old = LocalDate.of(2026, 10, 1)
        assertNull(v(date = old, previous = old).dateError)
        assertEquals(GoalDateError.IN_PAST, v(date = LocalDate.of(2026, 10, 2), previous = old).dateError)
    }
}
