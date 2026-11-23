package com.pockbloom.app.feature.goals

import androidx.lifecycle.ViewModelStore
import com.pockbloom.app.domain.calculation.LedgerError
import com.pockbloom.app.domain.model.TransactionType.INCOME
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.usecase.DeleteGoalUseCase
import com.pockbloom.app.domain.usecase.GoalMoneyUseCase
import com.pockbloom.app.domain.usecase.ObserveGoalsUseCase
import com.pockbloom.app.domain.usecase.SaveGoalUseCase
import com.pockbloom.app.testing.FakeGoalImageStore
import com.pockbloom.app.testing.FakeGoalLedgerRepository
import com.pockbloom.app.testing.FakeGoalRepository
import com.pockbloom.app.testing.FakeTransactionRepository
import com.pockbloom.app.testing.FakeUserSettingsRepository
import com.pockbloom.app.testing.fixedClock
import com.pockbloom.app.testing.goal
import com.pockbloom.app.testing.transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class GoalViewModelsTest {

    private val main = UnconfinedTestDispatcher()
    private val clock = fixedClock()
    private val transactions = FakeTransactionRepository(listOf(transaction("i", INCOME, 50_000, LocalDate.of(2026, 11, 1))))
    private val ledger = FakeGoalLedgerRepository()
    private val goals = FakeGoalRepository(ledger, transactions)
    private val images = FakeGoalImageStore()
    private val settings = FakeUserSettingsRepository()
    private val observe = ObserveGoalsUseCase(goals, ledger, transactions, settings)
    private val money = GoalMoneyUseCase(goals, settings, clock)

    @Before fun setUp() = Dispatchers.setMain(main)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun details(id: String) = GoalDetailsViewModel(id, observe, money, DeleteGoalUseCase(goals, images))
    private fun editor() = GoalEditorViewModel(null, goals, images, SaveGoalUseCase(goals, ledger, images, settings, clock), settings, clock)

    @Test fun `R7_8 the celebration shows once when the goal completes while the screen is on the back stack`() = runTest(main) {
        goals.insert(goal("g1", 10_000))
        val vm = details("g1")
        assertFalse(vm.events.value.celebrate)

        money.allocate("g1", "60", null)
        assertFalse(vm.events.value.celebrate)
        money.allocate("g1", "40", null) // reaches the target
        assertTrue(vm.events.value.celebrate)

        vm.dismissCelebration()
        money.withdraw("g1", "10", null)
        money.allocate("g1", "10", null) // completes again: no second celebration
        assertFalse(vm.events.value.celebrate)
    }

    @Test fun `R7_8 a goal that was already completed doesn't celebrate when opened`() = runTest(main) {
        goals.insert(goal("g1", 10_000, firstCompletedAt = 5))
        money.allocate("g1", "100", null)
        val vm = details("g1")
        assertTrue(vm.uiState.value is GoalDetailsUiState.Content)
        assertFalse(vm.events.value.celebrate)
    }

    @Test fun `undo and delete through the details screen`() = runTest(main) {
        goals.insert(goal("g1", 10_000))
        money.allocate("g1", "30", null)
        val vm = details("g1")
        vm.undo(ledger.allocations.value.single().id)
        assertEquals(Money.ZERO, (vm.uiState.value as GoalDetailsUiState.Content).details.progress.saved)
        vm.undo(ledger.allocations.value.first().id) // already undone
        assertEquals(LedgerError.ALREADY_REVERSED, vm.events.value.undoError)
        vm.delete()
        assertTrue(vm.events.value.deleted)
        assertEquals(GoalDetailsUiState.NotFound, vm.uiState.value)
    }

    @Test fun `a picked photo that is never saved is deleted when the editor closes`() = runTest(main) {
        val store = ViewModelStore()
        val vm = editor()
        store.put("editor", vm)
        images.nextImport = "goal_images/a.jpg"
        vm.onPhotoPicked("content://a")
        images.nextImport = "goal_images/b.jpg"
        vm.onPhotoPicked("content://b") // replaces the first copy
        assertEquals(listOf("goal_images/a.jpg"), images.deleted)
        store.clear()
        assertEquals(listOf("goal_images/a.jpg", "goal_images/b.jpg"), images.deleted)
    }

    @Test fun `a saved photo is kept when the editor closes, and an unreadable one shows an error`() = runTest(main) {
        val store = ViewModelStore()
        val vm = editor()
        store.put("editor", vm)
        images.nextImport = null
        vm.onPhotoPicked("content://broken")
        assertTrue(vm.uiState.value.imageFailed)
        assertNull(vm.uiState.value.imagePath)

        images.nextImport = "goal_images/ok.jpg"
        vm.onPhotoPicked("content://ok")
        vm.onTitleChange("Sneakers")
        vm.onTargetChange("150")
        vm.save()
        val savedId = vm.uiState.value.savedGoalId!!
        assertEquals("goal_images/ok.jpg", goals.getById(savedId)!!.imagePath)
        store.clear()
        assertTrue(images.deleted.isEmpty())
    }

    @Test fun `the money screen shows the refusal inline and the result after success`() = runTest(main) {
        goals.insert(goal("g1", 10_000))
        val vm = GoalMoneyViewModel("g1", isWithdraw = false, observe, money)
        vm.uiState.launchIn(backgroundScope)
        vm.onAmountChange("100.01")
        vm.save()
        assertEquals(LedgerError.MORE_THAN_REMAINING, vm.uiState.value.ledgerError)
        vm.onAmountChange("100")
        assertNull(vm.uiState.value.ledgerError)
        vm.save()
        assertEquals(Money(10_000), vm.uiState.value.doneAmount)
        vm.save() // a second tap after success does nothing
        assertEquals(1, ledger.allocations.value.size)
    }
}
