package com.pockbloom.app

import android.app.Application
import com.pockbloom.app.data.local.DefaultCategories
import com.pockbloom.app.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PockBloomApplication : Application() {

    lateinit var container: AppContainer
        private set

    /** Lives as long as the app process; used for start-up work only. */
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        applicationScope.launch {
            DefaultCategories.seedIfEmpty(container.database.categoryDao(), container.clock.nowMillis())
        }
    }
}
