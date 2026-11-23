package com.pockbloom.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pockbloom.app.MainActivity
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.core.util.MoneyFormatter
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.testing.ResetAppDataRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/** TEST_PLAN U2: onboarding on a fresh install, then never again. */
@RunWith(AndroidJUnit4::class)
class OnboardingFlowTest {

    private val reset = ResetAppDataRule(onboardingCompleted = false)
    private val compose = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(reset).around(compose)

    private fun waitFor(tag: String) = compose.waitUntilExactlyOneExists(hasTestTag(tag), 5_000)
    private fun next() = compose.onNodeWithTag("onboarding_next").performScrollTo().performClick()

    @Test
    fun u2_completeOnboardingThenItIsNotShownAgain() {
        waitFor(TestTags.screen("onboarding"))
        compose.onNodeWithTag("onboarding_privacy").assertIsDisplayed()
        next()

        compose.onNodeWithTag("onboarding_step").assertTextContains("Step 2 of 4")
        compose.onNodeWithTag("onboarding_nickname").performTextInput("Ana")
        compose.onNodeWithTag("currency_EUR").performScrollTo().performClick()
        next()

        compose.onNodeWithTag("onboarding_budget").performTextInput("0")
        next()
        compose.onNodeWithTag("onboarding_budget_support", useUnmergedTree = true).assertTextContains("more than 0", substring = true)
        compose.onNodeWithTag("onboarding_budget").performTextClearance()
        compose.onNodeWithTag("onboarding_budget").performTextInput("400")
        compose.onNodeWithTag("onboarding_starting_balance").performTextInput("250")
        next()

        compose.onNodeWithTag("onboarding_goal_title").performTextInput("Bike")
        compose.onNodeWithTag("onboarding_goal_target").performTextInput("300")
        next()

        // Home, personalised, with the starting balance counted in the tracked balance but not as income.
        waitFor(TestTags.screen("home"))
        compose.onNodeWithTag(TestTags.screen("home")).assertIsDisplayed()
        compose.onNodeWithText("Hi, Ana! 👋").assertIsDisplayed()
        val eur = { minor: Long -> MoneyFormatter.format(Money(minor), SupportedCurrency.EUR) }
        compose.onNodeWithTag("tracked_balance").performScrollTo().assertTextContains(eur(25_000))
        compose.onNodeWithTag("income_month").assertTextContains(eur(0))

        val prefs = runBlocking { reset.container.userPreferences.preferences.first() }
        assertTrue(prefs.onboardingCompleted)
        assertEquals(SupportedCurrency.EUR, prefs.activeCurrency)

        // "Restart": a recreated activity reads the stored flag and goes straight to Home.
        compose.activityRule.scenario.recreate()
        waitFor(TestTags.screen("home"))
        assertEquals(0, compose.onAllNodesWithTag(TestTags.screen("onboarding")).fetchSemanticsNodes().size)
    }

    @Test
    fun onboardingKeepsTypedDataOnRotation() {
        waitFor(TestTags.screen("onboarding"))
        next()
        compose.onNodeWithTag("onboarding_nickname").performTextInput("Mia")
        compose.activityRule.scenario.recreate()
        waitFor(TestTags.screen("onboarding"))
        compose.onNodeWithTag("onboarding_step").assertTextContains("Step 2 of 4")
        compose.onNodeWithTag("onboarding_nickname").assertTextContains("Mia")
    }

    @Test
    fun skippingEverythingStillFinishes() {
        waitFor(TestTags.screen("onboarding"))
        repeat(3) { next() }
        compose.onNodeWithTag("onboarding_skip_goal").performScrollTo().performClick()
        waitFor(TestTags.screen("home"))
        waitFor("set_budget_card")
    }
}
