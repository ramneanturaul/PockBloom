package com.pockbloom.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pockbloom.app.MainActivity
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.domain.model.TransactionType
import com.pockbloom.app.domain.validation.TransactionInput
import com.pockbloom.app.testing.ResetAppDataRule
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import java.time.LocalDate

/** Category management from Profile (FINANCIAL_RULES R5.1, R5.6, R5.7). */
@RunWith(AndroidJUnit4::class)
class CategoriesFlowTest {

    private val reset = ResetAppDataRule()
    private val compose = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(reset).around(compose)

    private fun categoryId(name: String) = runBlocking {
        reset.container.categoryRepository.getAll().first { it.name == name && it.type == TransactionType.EXPENSE }.id
    }

    private fun openCategories() {
        compose.onNodeWithTag(TestTags.tab("profile")).performClick()
        compose.onNodeWithTag("profile_categories").performClick()
        compose.onNodeWithTag(TestTags.screen("categories")).assertIsDisplayed()
        compose.waitUntilExactlyOneExists(hasTestTag("add_category"), 5_000)
    }

    @Test
    fun addCategoryAndRejectDuplicate() {
        openCategories()
        compose.onNodeWithTag("add_category").performScrollTo().performClick()
        compose.onNodeWithTag("category_name_field").performTextInput("Snacks")
        compose.onNodeWithTag("category_emoji_field").performTextInput("🍿")
        compose.onNodeWithTag("save_category").performClick()
        compose.waitUntilExactlyOneExists(hasText("Snacks"), 5_000)

        compose.onNodeWithTag("add_category").performScrollTo().performClick()
        compose.onNodeWithTag("category_name_field").performTextInput("snacks")
        compose.onNodeWithTag("category_emoji_field").performTextInput("🥨")
        compose.onNodeWithTag("save_category").performClick()
        compose.waitUntilExactlyOneExists(hasText("You already have a category with this name."), 5_000)
    }

    @Test
    fun removingAUsedCategoryArchivesIt() {
        val beauty = categoryId("Beauty")
        runBlocking {
            reset.container.saveTransaction(TransactionType.EXPENSE, TransactionInput("15", beauty, LocalDate.now(), ""))
        }
        openCategories()
        compose.onNodeWithTag("remove_category_$beauty").performClick()
        compose.onNodeWithTag("confirm_remove_category").performClick()
        compose.waitUntilExactlyOneExists(hasText("Archived (kept for past transactions)"), 5_000)
        assertTrue(runBlocking { reset.container.categoryRepository.getById(beauty)!!.isArchived })
        assertEquals(1, runBlocking { reset.container.database.transactionDao().count() })
    }

    @Test
    fun protectedCategoryHasNoRemoveButton() {
        openCategories()
        val other = categoryId("Other")
        compose.onNodeWithTag("category_row_$other").assertIsDisplayed()
        compose.onNodeWithTag("remove_category_$other").assertDoesNotExist()
    }
}
