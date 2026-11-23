package com.pockbloom.app

import android.app.Application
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
        // Opens the real or demo database (R13.3) and seeds the default categories; the UI waits for it.
        applicationScope.launch { container.start() }
    }
}
