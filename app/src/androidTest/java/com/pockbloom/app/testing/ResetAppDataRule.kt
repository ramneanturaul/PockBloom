package com.pockbloom.app.testing

import androidx.test.core.app.ApplicationProvider
import com.pockbloom.app.PockBloomApplication
import com.pockbloom.app.data.local.DefaultCategories
import com.pockbloom.app.di.AppContainer
import kotlinx.coroutines.runBlocking
import org.junit.rules.ExternalResource

/**
 * Wipes the app's real database and preferences before each UI test, then re-seeds the default
 * categories, so every test starts like a fresh install. Runs before the activity is launched.
 */
class ResetAppDataRule : ExternalResource() {
    val container: AppContainer
        get() = ApplicationProvider.getApplicationContext<PockBloomApplication>().container

    override fun before() = runBlocking {
        container.database.clearAllTables()
        container.userPreferences.clear()
        DefaultCategories.seedIfEmpty(container.database.categoryDao(), container.clock.nowMillis())
        Unit
    }
}
