package com.pockbloom.app.domain.validation

import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** FINANCIAL_RULES R4.1–R4.3 (amount rules R1 are covered in MoneyParserTest). */
class TransactionValidatorTest {

    private val today = LocalDate.of(2026, 11, 12)
    private fun input(amount: String = "12.50", category: Long? = 1, date: LocalDate = today, description: String = "") =
        TransactionInput(amount, category, date, description)

    @Test fun `valid input`() {
        val v = TransactionValidator.validate(input(), today)
        assertTrue(v.isValid)
        assertEquals(Money(1_250), v.amount)
    }

    @Test fun `R4_2 backdating is allowed down to 2000-01-01`() {
        assertTrue(TransactionValidator.validate(input(date = LocalDate.of(2000, 1, 1)), today).isValid)
        assertTrue(TransactionValidator.validate(input(date = today.minusYears(3)), today).isValid)
    }

    @Test fun `R4_2 a date before 2000 is rejected`() {
        val v = TransactionValidator.validate(input(date = LocalDate.of(1999, 12, 31)), today)
        assertEquals(DateError.TOO_EARLY, v.dateError)
        assertFalse(v.isValid)
    }

    @Test fun `R4_3 a future date is rejected, today is allowed`() {
        assertEquals(DateError.IN_FUTURE, TransactionValidator.validate(input(date = today.plusDays(1)), today).dateError)
        assertNull(TransactionValidator.validate(input(date = today), today).dateError)
    }

    @Test fun `R4_1 category is required`() {
        val v = TransactionValidator.validate(input(category = null), today)
        assertTrue(v.categoryMissing)
        assertFalse(v.isValid)
    }

    @Test fun `R4_1 description up to 120 characters is accepted, 121 is rejected`() {
        assertTrue(TransactionValidator.validate(input(description = "a".repeat(120)), today).isValid)
        val v = TransactionValidator.validate(input(description = "a".repeat(121)), today)
        assertTrue(v.descriptionTooLong)
        assertFalse(v.isValid)
    }

    @Test fun `R4_1 surrounding spaces don't count toward the description length`() {
        assertTrue(TransactionValidator.validate(input(description = "  " + "a".repeat(120) + "  "), today).isValid)
    }

    @Test fun `R1 amount errors are reported per field`() {
        assertEquals(AmountError.EMPTY, TransactionValidator.validate(input(amount = ""), today).amountError)
        assertEquals(AmountError.NOT_POSITIVE, TransactionValidator.validate(input(amount = "0"), today).amountError)
        assertEquals(AmountError.TOO_LARGE, TransactionValidator.validate(input(amount = "1000000.01"), today).amountError)
        assertEquals(AmountError.INVALID_FORMAT, TransactionValidator.validate(input(amount = "-3"), today).amountError)
    }

    @Test fun `several problems are reported together`() {
        val v = TransactionValidator.validate(input(amount = "", category = null, date = today.plusDays(2)), today)
        assertEquals(AmountError.EMPTY, v.amountError)
        assertTrue(v.categoryMissing)
        assertEquals(DateError.IN_FUTURE, v.dateError)
    }
}
