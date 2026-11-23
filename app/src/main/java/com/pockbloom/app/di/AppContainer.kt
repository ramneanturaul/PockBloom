package com.pockbloom.app.di

import android.content.Context
import com.pockbloom.app.core.common.AppClock
import com.pockbloom.app.data.local.PockBloomDatabase
import com.pockbloom.app.data.preferences.UserPreferencesDataSource

/**
 * Manual dependency wiring (DECISIONS D5.2). Created once by [com.pockbloom.app.PockBloomApplication].
 * Repositories are added here as features arrive in M2–M6.
 */
class AppContainer(context: Context) {
    val clock: AppClock = AppClock()
    val database: PockBloomDatabase by lazy { PockBloomDatabase.build(context) }
    val userPreferences: UserPreferencesDataSource by lazy { UserPreferencesDataSource(context) }
}
