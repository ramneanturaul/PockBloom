package com.pockbloom.app.domain.usecase

import com.pockbloom.app.domain.calculation.Weeks
import com.pockbloom.app.domain.model.WeeklySavingsTarget
import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.AmountParseResult
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.MoneyParser
import com.pockbloom.app.domain.repository.UserSettingsRepository
import com.pockbloom.app.domain.repository.WeeklyTargetRepository
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate

sealed interface SetWeeklyTargetResult {
    data object Saved : SetWeeklyTargetResult
    data class Invalid(val error: AmountError) : SetWeeklyTargetResult
}

/**
 * R8.1: the weekly target is written for the **current** week (by its Monday). Through carry-forward it
 * applies to the following weeks too, while past weeks keep the target they had.
 */
class SetWeeklyTargetUseCase(
    private val targets: WeeklyTargetRepository,
    private val settings: UserSettingsRepository,
    private val clock: Clock,
    private val progress: ProgressRecorder = ProgressRecorder.None,
) {
    suspend operator fun invoke(amountText: String): SetWeeklyTargetResult =
        when (val parsed = MoneyParser.parse(amountText)) {
            is AmountParseResult.Invalid -> SetWeeklyTargetResult.Invalid(parsed.error)
            is AmountParseResult.Valid -> {
                write(parsed.money)
                SetWeeklyTargetResult.Saved
            }
        }

    /** R8.1: a target of 0 means "no target" from this week on. */
    suspend fun clear() = write(Money.ZERO)

    private suspend fun write(amount: Money) {
        targets.setTarget(
            WeeklySavingsTarget(
                weekStart = Weeks.startOf(LocalDate.now(clock)),
                amount = amount,
                currencyCode = settings.settings.first().activeCurrency.code,
                updatedAt = clock.millis(),
            ),
        )
        progress.weeklyTargetChanged()
    }
}
