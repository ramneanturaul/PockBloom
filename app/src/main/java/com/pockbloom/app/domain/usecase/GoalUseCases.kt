package com.pockbloom.app.domain.usecase

import com.pockbloom.app.domain.calculation.BudgetCalculator
import com.pockbloom.app.domain.calculation.GoalCalculator
import com.pockbloom.app.domain.calculation.GoalLedgerRules
import com.pockbloom.app.domain.calculation.GoalProgress
import com.pockbloom.app.domain.calculation.LedgerDecision
import com.pockbloom.app.domain.calculation.LedgerEntry
import com.pockbloom.app.domain.calculation.LedgerError
import com.pockbloom.app.domain.calculation.LedgerRequest
import com.pockbloom.app.domain.model.Goal
import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.AmountParseResult
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.MoneyParser
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.domain.repository.GoalImageStore
import com.pockbloom.app.domain.repository.GoalLedgerRepository
import com.pockbloom.app.domain.repository.GoalRepository
import com.pockbloom.app.domain.repository.TransactionRepository
import com.pockbloom.app.domain.repository.UserSettingsRepository
import com.pockbloom.app.domain.validation.GoalInput
import com.pockbloom.app.domain.validation.GoalValidation
import com.pockbloom.app.domain.validation.GoalValidator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import java.time.Clock
import java.time.LocalDate
import java.util.UUID

/** The Vision Board: every goal with its progress, plus the free balance (R6.5, R7). */
data class GoalBoard(
    val currency: SupportedCurrency,
    val goals: List<GoalProgress>,
    /** F = T − A_all in the active currency. */
    val freeBalance: Money,
    /** A_all: everything set aside, all goals. */
    val totalSaved: Money,
)

data class GoalDetails(
    val currency: SupportedCurrency,
    val progress: GoalProgress,
    val history: List<LedgerEntry>,
    val freeBalance: Money,
    /** R11.6: a goal in another currency is shown read-only. */
    val isReadOnly: Boolean,
)

/** Recalculated from goals, the ledger and transactions on every change (core invariant). */
class ObserveGoalsUseCase(
    private val goals: GoalRepository,
    private val ledger: GoalLedgerRepository,
    private val transactions: TransactionRepository,
    private val settings: UserSettingsRepository,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun board(): Flow<GoalBoard> = settings.settings.flatMapLatest { s ->
        val currency = s.activeCurrency
        combine(goals.observeAll(), ledger.observeAllocations(), transactions.observeAll()) { allGoals, rows, txs ->
            val counted = rows.filter { it.currencyCode == currency.code }
            val totalSaved = counted.fold(Money.ZERO) { acc, r -> acc + r.signedAmount }
            GoalBoard(
                currency = currency,
                goals = GoalCalculator.board(allGoals, rows),
                freeBalance = BudgetCalculator.trackedBalance(txs, currency.code) - totalSaved,
                totalSaved = totalSaved,
            )
        }
    }

    /** Emits null when the goal doesn't exist (any more). */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun details(goalId: String): Flow<GoalDetails?> = settings.settings.flatMapLatest { s ->
        val currency = s.activeCurrency
        combine(goals.observeById(goalId), ledger.observeAllocations(), transactions.observeAll()) { goal, rows, txs ->
            goal?.let {
                val netSetAside = rows.filter { r -> r.currencyCode == currency.code }.fold(Money.ZERO) { acc, r -> acc + r.signedAmount }
                GoalDetails(
                    currency = currency,
                    progress = GoalCalculator.progress(it, rows),
                    history = GoalCalculator.history(it.id, rows),
                    freeBalance = BudgetCalculator.trackedBalance(txs, currency.code) - netSetAside,
                    isReadOnly = it.currencyCode != currency.code,
                )
            }
        }
    }
}

sealed interface SaveGoalResult {
    data class Saved(val goalId: String) : SaveGoalResult
    data class Invalid(val validation: GoalValidation) : SaveGoalResult
    data object NotFound : SaveGoalResult
}

/**
 * Creates or edits a goal (R7.1, R7.9). The image is imported by the caller beforehand
 * ([GoalImageStore.import]); this use case only stores its path and removes a replaced image file.
 */
class SaveGoalUseCase(
    private val goals: GoalRepository,
    private val ledger: GoalLedgerRepository,
    private val images: GoalImageStore,
    private val settings: UserSettingsRepository,
    private val clock: Clock,
    private val newId: () -> String = { UUID.randomUUID().toString() },
    private val progress: ProgressRecorder = ProgressRecorder.None,
) {
    /**
     * @param goalId null to create a new goal.
     * @param imagePath the image to keep or set (null = no image).
     */
    suspend operator fun invoke(goalId: String?, input: GoalInput, imagePath: String?): SaveGoalResult {
        val today = LocalDate.now(clock)
        val now = clock.millis()
        val existing = goalId?.let { goals.getById(it) ?: return SaveGoalResult.NotFound }
        val validation = GoalValidator.validate(input, today, previousDate = existing?.targetDate)
        if (!validation.isValid) return SaveGoalResult.Invalid(validation)
        val target = checkNotNull(validation.target)
        val title = input.title.trim()

        if (existing == null) {
            val goal = Goal(
                id = newId(),
                title = title,
                target = target,
                currencyCode = settings.settings.first().activeCurrency.code,
                imagePath = imagePath,
                targetDate = input.targetDate,
                firstCompletedAt = null,
                sortOrder = goals.nextSortOrder(),
                createdAt = now,
                updatedAt = now,
            )
            goals.insert(goal)
            progress.goalCreated()
            return SaveGoalResult.Saved(goal.id)
        }

        // R7.9: lowering the target below the saved amount completes the goal.
        val saved = GoalCalculator.saved(existing.id, ledger.observeAllocations().first())
        val edited = existing.copy(title = title, target = target, imagePath = imagePath, targetDate = input.targetDate, updatedAt = now)
        val completedNow = if (existing.firstCompletedAt == null) GoalLedgerRules.completedAt(edited, saved, now) else null
        goals.update(edited.copy(firstCompletedAt = existing.firstCompletedAt ?: completedNow))
        if (existing.imagePath != null && existing.imagePath != imagePath) images.delete(existing.imagePath)
        if (completedNow != null) progress.goalCompleted(existing.id)
        return SaveGoalResult.Saved(existing.id)
    }
}

sealed interface GoalMoneyResult {
    data class Done(val amount: Money) : GoalMoneyResult
    data class InvalidAmount(val error: AmountError) : GoalMoneyResult
    data class Refused(val error: LedgerError) : GoalMoneyResult
}

/** Set aside, take out and undo (R7.3–R7.5). Every write goes through the atomic ledger check. */
class GoalMoneyUseCase(
    private val goals: GoalRepository,
    private val settings: UserSettingsRepository,
    private val clock: Clock,
    private val newId: () -> String = { UUID.randomUUID().toString() },
    private val progress: ProgressRecorder = ProgressRecorder.None,
) {
    suspend fun allocate(goalId: String, amountText: String, note: String?): GoalMoneyResult =
        withAmount(amountText) { amount ->
            write(goalId) { state, request -> GoalLedgerRules.allocate(state, amount, request.copy(note = note)) }
        }

    suspend fun withdraw(goalId: String, amountText: String, note: String?): GoalMoneyResult =
        withAmount(amountText) { amount ->
            write(goalId) { state, request -> GoalLedgerRules.withdraw(state, amount, request.copy(note = note)) }
        }

    suspend fun reverse(goalId: String, allocationId: String): GoalMoneyResult =
        write(goalId) { state, request -> GoalLedgerRules.reverse(state, allocationId, request) }

    private suspend fun withAmount(text: String, block: suspend (Money) -> GoalMoneyResult): GoalMoneyResult =
        when (val parsed = MoneyParser.parse(text)) {
            is AmountParseResult.Invalid -> GoalMoneyResult.InvalidAmount(parsed.error)
            is AmountParseResult.Valid -> block(parsed.money)
        }

    private suspend fun write(
        goalId: String,
        rule: (com.pockbloom.app.domain.calculation.LedgerState, LedgerRequest) -> LedgerDecision,
    ): GoalMoneyResult {
        val currency = settings.settings.first().activeCurrency.code
        val request = LedgerRequest(id = newId(), now = clock.millis(), today = LocalDate.now(clock), note = null)
        return when (val decision = goals.appendToLedger(goalId, currency) { state -> rule(state, request) }) {
            is LedgerDecision.Accept -> {
                progress.goalMoneyMoved(completedGoalId = if (decision.completedAt != null) goalId else null)
                GoalMoneyResult.Done(decision.entry.amount)
            }
            is LedgerDecision.Reject -> GoalMoneyResult.Refused(decision.error)
        }
    }
}

/** R7.10: deletes the goal with its history (the saved money returns to the free balance) and its photo. */
class DeleteGoalUseCase(
    private val goals: GoalRepository,
    private val images: GoalImageStore,
) {
    suspend operator fun invoke(goalId: String): Boolean {
        val goal = goals.getById(goalId) ?: return false
        val deleted = goals.delete(goalId)
        if (deleted) goal.imagePath?.let(images::delete)
        return deleted
    }
}
