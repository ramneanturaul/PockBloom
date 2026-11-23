package com.pockbloom.app.ui

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pockbloom.app.MainActivity
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.domain.model.TransactionType
import com.pockbloom.app.domain.validation.TransactionInput
import com.pockbloom.app.testing.ResetAppDataRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/** TEST_PLAN U10 and U11, plus badges and the expense prefill, on the real app with its real database. */
@RunWith(AndroidJUnit4::class)
class RewardsFlowTest {

    private val reset = ResetAppDataRule()
    private val compose = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(reset).around(compose)

    private val container get() = reset.container

    private fun waitFor(tag: String) = compose.waitUntilExactlyOneExists(hasTestTag(tag), TIMEOUT)

    private fun awaitText(tag: String, text: String) = compose.waitUntil(TIMEOUT) {
        runCatching { compose.onNodeWithTag(tag).assertTextContains(text, substring = true) }.isSuccess
    }

    private fun awaitDescription(tag: String, text: String) = compose.waitUntil(TIMEOUT) {
        runCatching { compose.onNodeWithTag(tag).assert(hasContentDescription(text, substring = true)) }.isSuccess
    }

    private fun income(amount: String) = runBlocking {
        val category = container.categoryRepository.getAll().first { it.type == TransactionType.INCOME && it.name == "Allowance" }.id
        container.saveTransaction(TransactionType.INCOME, TransactionInput(amount, category, container.clock.today(), ""))
    }

    private fun transactionCount() = runBlocking { container.transactionRepository.observeAll().first().size }

    private companion object {
        const val TIMEOUT = 5_000L
    }

    @Test
    fun u11_dailyCheckInTwiceIncreasesTheStreakOnce() {
        waitFor("checkin_button")
        compose.onNodeWithTag("checkin_button").performScrollTo().performClick()
        waitFor("checkin_success")
        awaitDescription("streak_current", "Current streak: 1 day")
        waitFor("checkin_done")

        // A second check-in on the same day (the button is gone, so call the same use case directly).
        val second = runBlocking { container.gamification.checkIn() }
        assertEquals(false, second.isNewDay)

        compose.onNodeWithTag(TestTags.tab("rewards")).performClick()
        waitFor(TestTags.screen("rewards"))
        awaitDescription("streak_current", "Current streak: 1 day")
        awaitText("coins_total", "5 coins")
        val rewards = runBlocking { container.gamificationRepository.observeRewards().first() }
        assertEquals(listOf("daily:${container.clock.today()}"), rewards.map { it.key })
    }

    @Test
    fun rewardsTabShowsBadgesAndTheFirstTransactionReward() {
        income("50")
        compose.onNodeWithTag(TestTags.tab("rewards")).performClick()
        waitFor(TestTags.screen("rewards"))
        awaitText("coins_total", "15 coins") // 10 first transaction + 5 daily
        awaitDescription("badge_FIRST_STEP", "First Step badge, earned")
        compose.onNodeWithTag("badge_DREAMER").performScrollTo().assert(hasContentDescription("Dreamer badge, not earned yet", substring = true))
        compose.onNodeWithTag("checkin_done").performScrollTo().assertIsDisplayed() // logging income already counted today
    }

    @Test
    fun u10_canIAffordIt_notNowCreatesNoTransaction() {
        income("100")
        val before = transactionCount()
        compose.onNodeWithTag("afford_open").performScrollTo().performClick()
        waitFor(TestTags.screen("affordability"))
        compose.onNodeWithTag("afford_name").performTextInput("Sneakers")
        compose.onNodeWithTag("afford_price").performTextInput("150")
        compose.onNodeWithTag("afford_check").performClick()
        waitFor("afford_result")
        awaitText("afford_status", "More than free balance")
        compose.onNodeWithTag("afford_not_now").performScrollTo().performClick()

        waitFor(TestTags.screen("home"))
        assertEquals(before, transactionCount())
    }

    @Test
    fun canIAffordIt_recordThisExpenseOpensAPrefilledFormThatStillNeedsSaving() {
        income("100")
        compose.onNodeWithTag("afford_open").performScrollTo().performClick()
        waitFor(TestTags.screen("affordability"))
        compose.onNodeWithTag("afford_name").performTextInput("Book")
        compose.onNodeWithTag("afford_price").performTextInput("25")
        compose.onNodeWithTag("afford_check").performClick()
        waitFor("afford_result")
        awaitText("afford_status", "No budget")
        val before = transactionCount()
        compose.onNodeWithTag("afford_record").performScrollTo().performClick()

        waitFor(TestTags.screen("add_transaction"))
        compose.onNodeWithTag("amount_field").assertTextContains("25.00", substring = true)
        compose.onNodeWithTag("description_field").assertTextContains("Book", substring = true)
        assertEquals(before, transactionCount()) // R12.2: nothing recorded until the user saves
        compose.onNodeWithTag("save_transaction").performScrollTo().assertIsDisplayed()
    }
}
