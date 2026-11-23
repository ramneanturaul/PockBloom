package com.pockbloom.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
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
import com.pockbloom.app.domain.model.TransactionType
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.domain.validation.TransactionInput
import com.pockbloom.app.testing.ResetAppDataRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/** Profile and settings on the real app: nickname, currency (R11.5), demo mode (R13.3), delete all data (R13.1). */
@RunWith(AndroidJUnit4::class)
class SettingsFlowTest {

    private val reset = ResetAppDataRule()
    private val compose = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(reset).around(compose)

    private val container get() = reset.container
    private fun waitFor(tag: String) = compose.waitUntilExactlyOneExists(hasTestTag(tag), 10_000)

    @After fun tearDown() = runBlocking {
        if (container.awaitGraph().isDemo) container.setDemoMode(false)
    }

    private fun openProfile() {
        compose.onNodeWithTag(TestTags.tab("profile")).performClick()
        waitFor(TestTags.screen("profile"))
    }

    private fun income(amount: String) = runBlocking {
        val category = container.categoryRepository.getAll().first { it.type == TransactionType.INCOME && it.name == "Allowance" }.id
        container.saveTransaction(TransactionType.INCOME, TransactionInput(amount, category, container.clock.today(), ""))
    }

    @Test
    fun nicknameAppearsOnHomeAndTooLongIsRefused() {
        openProfile()
        compose.onNodeWithTag("profile_nickname").performClick()
        compose.onNodeWithTag("nickname_field").performTextInput("x".repeat(25))
        compose.onNodeWithTag("nickname_save").performClick()
        compose.onNodeWithText("Please keep it to 20 characters or fewer.").assertIsDisplayed()
        compose.onNodeWithTag("nickname_field").performTextClearance()
        compose.onNodeWithTag("nickname_field").performTextInput("Mia")
        compose.onNodeWithTag("nickname_save").performClick()
        compose.waitUntil(5_000) { runCatching { compose.onNodeWithTag("profile_nickname").assertTextContains("Mia", substring = true) }.isSuccess }

        compose.onNodeWithTag(TestTags.tab("home")).performClick()
        compose.waitUntil(5_000) { runCatching { compose.onNodeWithText("Hi, Mia! 👋").assertIsDisplayed() }.isSuccess }
    }

    @Test
    fun currencyChangeWithRecordsAsksFirstAndNeverConverts() {
        income("100")
        openProfile()
        compose.onNodeWithTag("profile_currency").performScrollTo().performClick()
        waitFor(TestTags.screen("currency"))
        compose.onNodeWithTag("currency_EUR").performClick()
        waitFor("confirm_currency")
        compose.onNodeWithText("Your existing records stay in RON and won't be converted", substring = true).assertIsDisplayed()
        compose.onNodeWithTag("confirm_currency_cancel").performClick()
        assertEquals(SupportedCurrency.RON, runBlocking { container.userPreferences.preferences.first().activeCurrency })

        compose.onNodeWithTag("currency_EUR").performClick()
        waitFor("confirm_currency")
        compose.onNodeWithTag("confirm_currency").performClick()
        waitFor("currency_changed")
        assertEquals(SupportedCurrency.EUR, runBlocking { container.userPreferences.preferences.first().activeCurrency })
        val stored = runBlocking { container.transactionRepository.observeAll().first().single() }
        assertEquals("RON", stored.currencyCode)
        assertEquals(10_000L, stored.amount.minor)
    }

    @Test
    fun demoModeShowsSampleDataAndTurningItOffBringsRealDataBack() {
        income("77")
        openProfile()
        compose.onNodeWithTag("profile_demo").performScrollTo().performClick()
        compose.onNodeWithTag("confirm_demo_on").performClick()

        // The app restarts on the demo database: Home with the banner and sample goals.
        waitFor("demo_banner")
        compose.onNodeWithTag(TestTags.tab("goals")).performClick()
        compose.waitUntil(5_000) { runCatching { compose.onNodeWithText("Summer trip", substring = true).assertIsDisplayed() }.isSuccess }

        openProfile()
        compose.onNodeWithTag("profile_demo").performScrollTo().performClick()
        compose.onNodeWithTag("confirm_demo_off").performClick()
        compose.waitUntil(10_000) { runCatching { compose.onNodeWithTag(TestTags.screen("home")).assertIsDisplayed() }.isSuccess }
        compose.waitUntil(5_000) { compose.onAllNodes(hasTestTag("demo_banner")).fetchSemanticsNodes().isEmpty() }
        assertFalse(runBlocking { container.awaitGraph().isDemo })
        assertEquals(7_700L, runBlocking { container.transactionRepository.observeAll().first().single().amount.minor })
    }

    @Test
    fun deleteAllDataNeedsTwoConfirmationsThenStartsOnboarding() {
        income("50")
        openProfile()
        compose.onNodeWithTag("profile_delete_all").performScrollTo().performClick()
        compose.onNodeWithTag("confirm_delete_1_cancel").performClick()
        assertEquals(1, runBlocking { container.transactionRepository.observeAll().first().size })

        compose.onNodeWithTag("profile_delete_all").performScrollTo().performClick()
        compose.onNodeWithTag("confirm_delete_1").performClick()
        compose.onNodeWithText("This can't be undone", substring = true).assertIsDisplayed()
        compose.onNodeWithTag("confirm_delete_2").performClick()

        waitFor(TestTags.screen("onboarding"))
        assertTrue(runBlocking { container.transactionRepository.observeAll().first().isEmpty() })
        assertFalse(runBlocking { container.userPreferences.preferences.first().onboardingCompleted })
    }

    @Test
    fun privacyScreenExplainsLocalStorage() {
        openProfile()
        compose.onNodeWithTag("profile_privacy").performScrollTo().performClick()
        waitFor(TestTags.screen("privacy"))
        compose.onNodeWithText("Stored only on this phone").assertIsDisplayed()
    }
}
