package com.pockbloom.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pockbloom.app.MainActivity
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.testing.ResetAppDataRule
import androidx.compose.ui.test.hasTestTag
import org.junit.Before
import org.junit.Rule
import org.junit.rules.RuleChain
import org.junit.Test
import org.junit.runner.RunWith

/** TEST_PLAN U1: the app opens and the bottom bar navigates between all tabs. */
@RunWith(AndroidJUnit4::class)
class NavigationTest {

    private val reset = ResetAppDataRule()
    private val compose = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(reset).around(compose)

    /** The app first opens its database and reads the settings (M6), then shows Home. */
    @Before fun waitForHome() {
        compose.waitUntilExactlyOneExists(hasTestTag(TestTags.screen("home")), 10_000)
    }

    @Test
    fun appOpensOnHome() {
        compose.onNodeWithTag(TestTags.screen("home")).assertIsDisplayed()
        compose.onNodeWithTag(TestTags.tab("home")).assertIsSelected()
    }

    @Test
    fun bottomBarReachesEveryTab() {
        listOf("calendar", "goals", "rewards", "profile", "home").forEach { tab ->
            compose.onNodeWithTag(TestTags.tab(tab)).performClick()
            compose.onNodeWithTag(TestTags.screen(tab)).assertIsDisplayed()
            compose.onNodeWithTag(TestTags.tab(tab)).assertIsSelected()
        }
    }

    @Test
    fun backFromTabReturnsHome() {
        compose.onNodeWithTag(TestTags.tab("goals")).performClick()
        pressBack()
        compose.onNodeWithTag(TestTags.screen("home")).assertIsDisplayed()
    }

    @Test
    fun quickAddOpensAndCloses() {
        compose.onNodeWithTag(TestTags.QUICK_ADD).performClick()
        compose.onNodeWithTag(TestTags.screen("add_transaction")).assertIsDisplayed()
        pressBack()
        compose.onNodeWithTag(TestTags.screen("home")).assertIsDisplayed()
    }

    /** System back, dispatched through the activity (independent of window focus on headless emulators). */
    private fun pressBack() {
        compose.waitForIdle() // let the previous navigation finish before pressing back
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }
}
