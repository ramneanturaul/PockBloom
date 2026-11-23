package com.pockbloom.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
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
import com.pockbloom.app.domain.validation.TransactionInput
import com.pockbloom.app.feature.calendar.CalendarTags
import com.pockbloom.app.testing.ResetAppDataRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import java.time.LocalDate

/** TEST_PLAN U6 and the weekly target, on the real app with its real database. */
@RunWith(AndroidJUnit4::class)
class CalendarFlowTest {

    private val reset = ResetAppDataRule()
    private val compose = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(reset).around(compose)

    private val container get() = reset.container
    private val today: LocalDate get() = container.clock.today()
    private fun ron(minor: Long) = MoneyFormatter.format(Money(minor), SupportedCurrency.RON)

    private fun categoryId(name: String) = runBlocking {
        container.categoryRepository.getAll().first { it.name == name && it.type == TransactionType.EXPENSE }.id
    }

    private fun waitFor(tag: String) = compose.waitUntilExactlyOneExists(hasTestTag(tag), TIMEOUT)

    private fun awaitText(tag: String, text: String) = compose.waitUntil(TIMEOUT) {
        runCatching { compose.onNodeWithTag(tag).assertTextContains(text, substring = true) }.isSuccess
    }

    private fun openCalendar() {
        compose.onNodeWithTag(TestTags.tab("calendar")).performClick()
        waitFor(CalendarTags.day(today))
    }

    private companion object {
        const val TIMEOUT = 5_000L
    }

    @Test
    fun u6_expenseAddedWithQuickAddIsFoundOnTodayInTheCalendar() {
        runBlocking { container.setMonthlyBudget("500") }
        compose.onNodeWithTag(TestTags.QUICK_ADD).performClick()
        compose.onNodeWithTag("amount_field").performTextInput("12.50")
        waitFor("category_chip_${categoryId("Food")}")
        compose.onNodeWithTag("category_chip_${categoryId("Food")}").performClick()
        compose.onNodeWithTag("save_transaction").performScrollTo().performClick()
        waitFor(TestTags.screen("home")) // saving runs on a background thread, then the form closes

        openCalendar()
        compose.onNodeWithTag(CalendarTags.day(today)).performClick()
        val id = runBlocking { container.transactionRepository.observeAll().first().single().id }
        waitFor("transaction_row_$id")
        compose.onNodeWithTag("transaction_row_$id").performScrollTo().assertIsDisplayed()
        awaitText(CalendarTags.DAY_EXPENSES, ron(1_250))
        // 12.50 of a 500.00 budget is always within 85% of the plan for any day of the month (R9).
        compose.onNodeWithTag(CalendarTags.day(today)).assert(hasContentDescription("On track", substring = true))

        // Tapping the row opens its details.
        compose.onNodeWithTag("transaction_row_$id").performClick()
        compose.onNodeWithTag(TestTags.screen("transaction_details")).assertIsDisplayed()
    }

    @Test
    fun backdatedTransactionIsFoundInThePreviousMonth() {
        val lastMonthDay = today.minusMonths(1).withDayOfMonth(15)
        runBlocking {
            container.saveTransaction(TransactionType.EXPENSE, TransactionInput("30", categoryId("Outings"), lastMonthDay, "Cinema"))
        }
        val id = runBlocking { container.transactionRepository.observeAll().first().single().id }

        openCalendar()
        compose.onNodeWithTag(CalendarTags.NEXT).assertIsNotEnabled() // the current month is the latest
        compose.onNodeWithTag(CalendarTags.PREVIOUS).performClick()
        waitFor(CalendarTags.day(lastMonthDay))
        compose.onNodeWithTag(CalendarTags.day(lastMonthDay)).performClick()
        waitFor("transaction_row_$id")
        awaitText(CalendarTags.DAY_EXPENSES, ron(3_000))
        // No budget was set: activity dot only (R9 "No budget").
        compose.onNodeWithTag(CalendarTags.day(lastMonthDay)).assert(hasContentDescription("Activity", substring = true))

        // "Today" goes back to the current month.
        compose.onNodeWithTag(CalendarTags.TODAY).performClick()
        waitFor(CalendarTags.day(today))
    }

    @Test
    fun emptyDayShowsAFriendlyEmptyState() {
        openCalendar()
        compose.onNodeWithTag(CalendarTags.day(today)).performClick()
        compose.onNodeWithTag(CalendarTags.DAY_EMPTY).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun weeklyTargetCanBeSetEditedAndRemoved() {
        openCalendar()
        compose.onNodeWithTag(CalendarTags.WEEK_SET).performScrollTo().performClick()
        compose.onNodeWithTag(TestTags.screen("weekly_target")).assertIsDisplayed()

        // Validation: 0 is rejected inline (R1.4).
        compose.onNodeWithTag("weekly_amount_field").performTextInput("0")
        compose.onNodeWithTag("save_weekly_target").performClick()
        compose.onNodeWithTag(TestTags.screen("weekly_target")).assertIsDisplayed()

        compose.onNodeWithTag("weekly_amount_field").performTextClearance()
        compose.onNodeWithTag("weekly_amount_field").performTextInput("70")
        compose.onNodeWithTag("save_weekly_target").performClick()

        waitFor(CalendarTags.WEEK_PROGRESS)
        compose.onNodeWithTag(CalendarTags.WEEK_PROGRESS).performScrollTo()
            .assert(hasContentDescription("${ron(0)} of ${ron(7_000)}", substring = true))

        compose.onNodeWithTag(CalendarTags.WEEK_EDIT).performScrollTo().performClick()
        compose.onNodeWithTag("remove_weekly_target").performScrollTo().performClick()
        waitFor(CalendarTags.WEEK_SET)
    }
}
