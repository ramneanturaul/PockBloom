package com.pockbloom.app.ui

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasContentDescription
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
import com.pockbloom.app.domain.usecase.SaveGoalResult
import com.pockbloom.app.domain.validation.GoalInput
import com.pockbloom.app.domain.validation.TransactionInput
import com.pockbloom.app.testing.ResetAppDataRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/** TEST_PLAN U7 and U8, plus completion, undo and delete, on the real app with its real database. */
@RunWith(AndroidJUnit4::class)
class GoalFlowTest {

    private val reset = ResetAppDataRule()
    private val compose = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(reset).around(compose)

    private val container get() = reset.container
    private fun ron(minor: Long) = MoneyFormatter.format(Money(minor), SupportedCurrency.RON)

    private fun waitFor(tag: String) = compose.waitUntilExactlyOneExists(hasTestTag(tag), TIMEOUT)

    private fun awaitText(tag: String, text: String) = compose.waitUntil(TIMEOUT) {
        runCatching { compose.onNodeWithTag(tag).assertTextContains(text, substring = true) }.isSuccess
    }

    /** The error text lives inside the amount field, so it is found in the unmerged tree. */
    private fun awaitError(text: String) = compose.waitUntil(TIMEOUT) {
        runCatching { compose.onNodeWithTag("goal_money_error", useUnmergedTree = true).assertTextContains(text, substring = true) }.isSuccess
    }

    private fun awaitDescription(tag: String, text: String) = compose.waitUntil(TIMEOUT) {
        runCatching { compose.onNodeWithTag(tag).assert(hasContentDescription(text, substring = true)) }.isSuccess
    }

    private fun income(amount: String) = runBlocking {
        val category = container.categoryRepository.getAll().first { it.type == TransactionType.INCOME && it.name == "Allowance" }.id
        container.saveTransaction(TransactionType.INCOME, TransactionInput(amount, category, container.clock.today(), ""))
    }

    private fun createGoal(title: String, target: String): String = runBlocking {
        (container.saveGoal(null, GoalInput(title, target, null), null) as SaveGoalResult.Saved).goalId
    }

    private fun openGoal(id: String) {
        compose.onNodeWithTag(TestTags.tab("goals")).performClick()
        waitFor("goal_card_$id")
        compose.onNodeWithTag("goal_card_$id").performScrollTo().performClick()
        waitFor("goal_progress")
    }

    private fun setAside(amount: String) {
        compose.onNodeWithTag("goal_add_money").performScrollTo().performClick()
        compose.onNodeWithTag("goal_money_amount").performTextInput(amount)
        compose.onNodeWithTag("goal_money_save").performScrollTo().performClick()
    }

    private companion object {
        const val TIMEOUT = 5_000L
    }

    @Test
    fun u7_createGoalFromTheEmptyVisionBoard() {
        compose.onNodeWithTag(TestTags.tab("goals")).performClick()
        waitFor("goals_empty")
        compose.onNodeWithTag("new_goal_button").performClick()
        compose.onNodeWithTag(TestTags.screen("goal_editor")).assertIsDisplayed()

        // Validation: a name is required (R7.1).
        compose.onNodeWithTag("goal_target_field").performTextInput("200")
        compose.onNodeWithTag("save_goal").performScrollTo().performClick()
        compose.onNodeWithText("Give your goal a name.").assertIsDisplayed()

        compose.onNodeWithTag("goal_title_field").performTextInput("Headphones")
        compose.onNodeWithTag("save_goal").performScrollTo().performClick()

        // The new goal opens its details; back returns to the board, which now shows it.
        waitFor(TestTags.screen("goal_details"))
        awaitDescription("goal_progress", "${ron(0)} of ${ron(20_000)}")
        compose.onNodeWithTag("goal_image_placeholder").assertIsDisplayed()
        compose.onNodeWithTag("goal_history_empty").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("top_bar_back").performClick()
        val id = runBlocking { container.goalRepository.observeAll().first().single().id }
        waitFor("goal_card_$id")
    }

    @Test
    fun u8_allocateUpdatesProgressBoardAndDashboard() {
        income("350")
        val id = createGoal("Headphones", "200")
        openGoal(id)

        compose.onNodeWithTag("goal_add_money").performScrollTo().performClick()
        awaitText("goal_money_free", ron(35_000))
        // R7.3: more than the goal still needs, then more than the free balance, are refused inline.
        compose.onNodeWithTag("goal_money_amount").performTextInput("250")
        compose.onNodeWithTag("goal_money_save").performScrollTo().performClick()
        awaitError("more than this goal still needs")
        compose.onNodeWithTag("goal_money_amount").performTextClearance()
        compose.onNodeWithTag("goal_money_amount").performTextInput("100")
        compose.onNodeWithTag("goal_money_save").performScrollTo().performClick()
        waitFor("goal_money_done")
        compose.onNode(hasText("Your dream just got a little closer! 🌱")).assertIsDisplayed()
        compose.onNodeWithTag("goal_money_close").performClick()

        awaitDescription("goal_progress", "${ron(10_000)} of ${ron(20_000)}, 50%")
        awaitText("goal_remaining", ron(10_000))

        compose.onNodeWithTag("top_bar_back").performClick()
        awaitText("goals_free_balance", ron(25_000))
        awaitText("goals_total_saved", ron(10_000))

        compose.onNodeWithTag(TestTags.tab("home")).performClick()
        awaitText("home_total_saved", ron(10_000))
        awaitText("free_balance", ron(25_000))
        waitFor("home_goal_$id")
    }

    @Test
    fun completingAGoalCelebratesOnceAndUndoMakesItActiveAgain() {
        income("100")
        val id = createGoal("Sneakers", "150")
        openGoal(id)

        // R7.3: more than the free balance (100) is refused.
        setAside("150")
        awaitError("more than you have free")
        compose.onNodeWithTag("top_bar_back").performClick()

        income("50")
        setAside("150")
        waitFor("goal_money_done")
        compose.onNodeWithTag("goal_money_close").performClick()

        waitFor("goal_celebration")
        compose.onNodeWithTag("celebration_ok").performClick()
        waitFor("goal_completed")
        compose.onNodeWithTag("goal_add_money").assertIsNotEnabled()

        // R7.5: undo the allocation → the goal is active again, nothing celebrates a second time.
        val allocationId = runBlocking { container.goalLedgerRepository.observeAllocations().first().single().id }
        compose.onNodeWithTag("undo_$allocationId").performScrollTo().performClick()
        compose.onNodeWithTag("confirm_undo").performClick()
        awaitText("goal_remaining", ron(15_000))
        compose.onNodeWithText("Undone", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun deletingAGoalReturnsItsMoneyToTheFreeBalance() {
        income("300")
        val id = createGoal("Trip", "500")
        runBlocking { container.goalMoney.allocate(id, "120", null) }
        openGoal(id)

        compose.onNodeWithTag("goal_delete").performClick()
        compose.onNodeWithText("${ron(12_000)} will go back to your free balance", substring = true).assertIsDisplayed()
        compose.onNodeWithTag("confirm_delete_goal").performClick()

        waitFor("goals_empty")
        awaitText("goals_free_balance", ron(30_000))
        awaitText("goals_total_saved", ron(0))
    }

    @Test
    fun takingMoneyOutIsLimitedToTheSavedAmount() {
        income("300")
        val id = createGoal("Trip", "500")
        runBlocking { container.goalMoney.allocate(id, "50", null) }
        openGoal(id)

        compose.onNodeWithTag("goal_take_out").performScrollTo().performClick()
        compose.onNodeWithTag("goal_money_amount").performTextInput("60")
        compose.onNodeWithTag("goal_money_save").performScrollTo().performClick()
        awaitError("more than is saved")
        compose.onNodeWithTag("goal_money_amount").performTextClearance()
        compose.onNodeWithTag("goal_money_amount").performTextInput("20")
        compose.onNodeWithTag("goal_money_save").performScrollTo().performClick()
        waitFor("goal_money_done")
        compose.onNodeWithTag("goal_money_close").performClick()
        awaitDescription("goal_progress", "${ron(3_000)} of ${ron(50_000)}")
    }
}
