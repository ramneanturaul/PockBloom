package com.pockbloom.app.core.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.core.designsystem.component.LoadingState
import com.pockbloom.app.data.preferences.UserPreferences
import com.pockbloom.app.di.appContainer
import com.pockbloom.app.feature.onboarding.OnboardingScreen
import kotlinx.coroutines.flow.map

/**
 * Keeps one [ViewModelStore] per database generation. It lives in the activity's ViewModel, so screens keep
 * their state on rotation, and the stores of an older generation are cleared when the app switches databases.
 */
class GenerationStores : ViewModel() {
    private val stores = mutableMapOf<Int, ViewModelStore>()

    fun ownerFor(generation: Int): ViewModelStoreOwner {
        val store = stores.getOrPut(generation) { ViewModelStore() }
        return object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore = store
        }
    }

    fun release(generation: Int) {
        stores.remove(generation)?.clear()
    }

    override fun onCleared() {
        stores.values.forEach { it.clear() }
        stores.clear()
    }
}

/**
 * Root of the UI: waits until the database is open, shows onboarding until it is completed (only once, it is
 * stored in preferences), then the main app. After "Delete all data" or switching demo mode a new database
 * generation starts with fresh screens and ViewModels, so nothing from the previous data stays on screen.
 */
@Composable
fun PockBloomRoot() {
    val container = appContainer()
    val session by container.session.collectAsStateWithLifecycle()
    val onboardingFlow = remember(container) { container.userPreferences.preferences.map<UserPreferences, Boolean?> { it.onboardingCompleted } }
    val onboardingDone by onboardingFlow.collectAsStateWithLifecycle(initialValue = null)
    val graph = session
    val done = onboardingDone

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (graph == null || done == null) {
            LoadingState(Modifier.fillMaxSize().testTag(TestTags.screen("starting")))
            return@Surface
        }
        val stores: GenerationStores = viewModel()
        key(graph.generation) {
            val owner = stores.ownerFor(graph.generation)
            DisposableEffect(graph.generation) {
                onDispose { if (container.session.value?.generation != graph.generation) stores.release(graph.generation) }
            }
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                if (done) PockBloomApp() else OnboardingScreen()
            }
        }
    }
}
