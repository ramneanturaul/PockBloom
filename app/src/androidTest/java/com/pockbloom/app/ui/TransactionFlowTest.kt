package com.pockbloom.app.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pockbloom.app.MainActivity
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.core.util.MoneyFormatter
import com.pockbloom.app.domain.model.TransactionType
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.domain.usecase.SaveTransactionResult
import com.pockbloom.app.domain.validation.TransactionInput
import com.pockbloom.app.testing.ResetAppDataRule
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import java.time.LocalDate

/** TEST_PLAN U3, U4, U5, U9, U12 on the real app with its real database. */
@RunWith(AndroidJUnit4::class)
class TransactionFlowTest {

    private val reset = ResetAppDataRule()
    private val compose = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(reset).around(compose)

    private val container get() = reset.container
    private fun ron(minor: Long) = MoneyFormatter.format(Money(minor), SupportedCurrency.RON)

    private fun categoryId(name: String, type: TransactionType = TransactionType.EXPENSE) = runBlocking {
        container.categoryRepository.getAll().first { it.name == name && it.type == type }.id
    }

    private fun setBudget(amount: String) = runBlocking { container.setMonthlyBudget(amount) }

    /** Room emits on a background thread, so wait for the data instead of assuming it is already shown. */
    private fun waitFor(tag: String) = compose.waitUntilExactlyOneExists(hasTestTag(tag), TIMEOUT)

    private fun awaitText(tag: String, text: String) {
        compose.waitUntil(TIMEOUT) {
            runCatching { compose.onNodeWithTag(tag).assertTextContains(text, substring = true) }.isSuccess
        }
    }

    private companion object {
        const val TIMEOUT = 5_000L
    }

    @Test
    fun u3_u4_addExpenseViaQuickAddUpdatesDashboard() {
        setBudget("500")
        awaitText("remaining_budget", ron(50_000))

        compose.onNodeWithTag(TestTags.QUICK_ADD).performClick()
        compose.onNodeWithTag("amount_field").performTextInput("12.50")
        waitFor("category_chip_${categoryId("Food")}")
        compose.onNodeWithTag("category_chip_${categoryId("Food")}").performClick()
        compose.onNodeWithTag("save_transaction").performScrollTo().performClick()

        compose.onNodeWithTag(TestTags.screen("home")).assertIsDisplayed()
        awaitText("expenses_month", ron(1_250))
        awaitText("remaining_budget", ron(48_750))
        compose.onNodeWithTag("budget_progress").assertIsDisplayed()
        // No income logged yet: tracked balance is negative and the neutral hint shows (R6.10).
        awaitText("tracked_balance", "-12.50")
        waitFor("negative_balance_hint")
        // R6.11: S is 0 because no money is logged; the dashboard explains it and offers to add income.
        waitFor("log_income_hint")
        compose.onNodeWithTag("log_income_button").performClick()
        compose.onNodeWithTag(TestTags.screen("add_transaction")).assertIsDisplayed()
        compose.onNodeWithTag("type_income").assertIsSelected()
        assertEquals(1, runBlocking { container.database.transactionDao().count() })
    }

    @Test
    fun u4_incomeRaisesAvailableToSpend() {
        setBudget("500")
        compose.onNodeWithTag(TestTags.QUICK_ADD).performClick()
        compose.onNodeWithTag("type_income").performClick()
        compose.onNodeWithTag("amount_field").performTextInput("200")
        waitFor("category_chip_${categoryId("Allowance", TransactionType.INCOME)}")
        compose.onNodeWithTag("category_chip_${categoryId("Allowance", TransactionType.INCOME)}").performClick()
        compose.onNodeWithTag("save_transaction").performScrollTo().performClick()

        awaitText("income_month", ron(20_000))
        awaitText("available_to_spend", ron(20_000)) // S = min(R=500, F=200)
        compose.onNodeWithTag("log_income_hint").assertDoesNotExist()
    }

    @Test
    fun u5_invalidAmountsShowInlineErrorsAndSaveNothing() {
        compose.onNodeWithTag(TestTags.QUICK_ADD).performClick()
        compose.onNodeWithTag("save_transaction").performScrollTo().performClick()
        compose.onNodeWithText("Please enter an amount.").assertIsDisplayed()
        compose.onNodeWithTag("category_error").assertIsDisplayed()

        compose.onNodeWithTag("amount_field").performTextInput("0")
        compose.onNodeWithTag("save_transaction").performScrollTo().performClick()
        compose.onNodeWithText("The amount needs to be more than 0.").assertIsDisplayed()

        compose.onNodeWithTag("amount_field").performTextClearance()
        compose.onNodeWithTag("amount_field").performTextInput("1000000.01")
        compose.onNodeWithTag("save_transaction").performScrollTo().performClick()
        compose.onNodeWithText("That's more than 1,000,000. Please check the amount.").assertIsDisplayed()

        compose.onNodeWithTag(TestTags.screen("add_transaction")).assertIsDisplayed()
        assertEquals(0, runBlocking { container.database.transactionDao().count() })
    }

    @Test
    fun u9_editThenDeleteWithConfirmation() {
        val id = runBlocking {
            val result = container.saveTransaction(
                TransactionType.EXPENSE,
                TransactionInput("10", categoryId("Food"), LocalDate.now(), "Pizza"),
            )
            (result as SaveTransactionResult.Saved).id
        }
        waitFor("transaction_row_$id")
        compose.onNodeWithTag("transaction_row_$id").performScrollTo().performClick()
        awaitText("details_amount", ron(1_000))

        compose.onNodeWithTag("edit_transaction").performClick()
        compose.waitUntilExactlyOneExists(hasTestTag("amount_field") and hasText("10.00"), TIMEOUT)
        compose.onNodeWithTag("amount_field").performTextClearance()
        compose.onNodeWithTag("amount_field").performTextInput("20")
        compose.onNodeWithTag("save_transaction").performScrollTo().performClick()

        awaitText("details_amount", ron(2_000))

        compose.onNodeWithTag("delete_transaction").performScrollTo().performClick()
        compose.onNodeWithTag("confirm_delete").performClick()

        compose.onNodeWithTag(TestTags.screen("home")).assertIsDisplayed()
        compose.waitUntilExactlyOneExists(hasText("No transactions yet"), TIMEOUT)
        assertEquals(0, runBlocking { container.database.transactionDao().count() })
    }

    @Test
    fun u12_rotationKeepsEnteredFormData() {
        compose.onNodeWithTag(TestTags.QUICK_ADD).performClick()
        compose.onNodeWithTag("amount_field").performTextInput("7.25")
        compose.onNodeWithTag("description_field").performTextInput("Bus ticket")

        compose.activityRule.scenario.recreate()

        compose.onNodeWithTag(TestTags.screen("add_transaction")).assertIsDisplayed()
        compose.onNodeWithTag("amount_field").assert(hasText("7.25"))
        compose.onNodeWithTag("description_field").assert(hasText("Bus ticket"))
    }

    @Test
    fun budgetCanBeSetFromTheEmptyState() {
        waitFor("set_budget_button")
        compose.onNodeWithTag("set_budget_button").performClick()
        compose.onNodeWithTag("budget_amount_field").performTextInput("300")
        compose.onNodeWithTag("save_budget").performClick()
        awaitText("remaining_budget", ron(30_000))
    }

    @Test
    fun transactionListFiltersByType() {
        runBlocking {
            container.saveTransaction(TransactionType.EXPENSE, TransactionInput("5", categoryId("Food"), LocalDate.now(), "Snack"))
            container.saveTransaction(
                TransactionType.INCOME,
                TransactionInput("50", categoryId("Gifts", TransactionType.INCOME), LocalDate.now(), "Birthday"),
            )
        }
        waitFor("see_all_transactions")
        // Pressed through its accessibility action: once scrolled into view, the button can sit under the + button.
        compose.onNodeWithTag("see_all_transactions").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        awaitText("list_totals", "Income ${ron(5_000)} · Expenses ${ron(500)}")
        compose.onNodeWithTag("filter_type_income").performClick()
        compose.waitUntilExactlyOneExists(hasText("Birthday", substring = true), TIMEOUT)
        awaitText("list_totals", "Income ${ron(5_000)} · Expenses ${ron(0)}")
    }
}
