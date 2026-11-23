package com.pockbloom.app.feature.calendar

import com.pockbloom.app.core.designsystem.component.PockTextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.createSavedStateHandle
import com.pockbloom.app.R
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.core.designsystem.PockColors
import com.pockbloom.app.core.designsystem.PockSpacing
import com.pockbloom.app.core.designsystem.component.EmptyState
import com.pockbloom.app.core.designsystem.component.ErrorState
import com.pockbloom.app.core.designsystem.component.LoadingState
import com.pockbloom.app.core.designsystem.component.PockCard
import com.pockbloom.app.core.designsystem.component.PockProgressBar
import com.pockbloom.app.core.designsystem.component.PockSaveButton
import com.pockbloom.app.core.designsystem.component.PockSecondaryButton
import com.pockbloom.app.core.util.DateFormatter
import com.pockbloom.app.core.util.MoneyFormatter
import com.pockbloom.app.di.appContainer
import com.pockbloom.app.domain.calculation.DayStatus
import com.pockbloom.app.domain.calculation.WeekSummary
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.money.SupportedCurrency
import com.pockbloom.app.domain.usecase.CalendarView
import com.pockbloom.app.feature.transactions.TransactionRow

/** Calendar tab: month grid with day statuses (R9), weekly savings target (R8) and the selected day's list. */
@Composable
fun CalendarScreen(
    onOpenTransaction: (String) -> Unit,
    onEditWeeklyTarget: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val container = appContainer()
    val viewModel: CalendarViewModel = viewModel {
        CalendarViewModel(container.observeCalendar, container.clock.clock, createSavedStateHandle())
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PockSpacing.screenHorizontal, vertical = PockSpacing.md)
            .testTag(TestTags.screen("calendar")),
        verticalArrangement = Arrangement.spacedBy(PockSpacing.md),
    ) {
        Text(
            stringResource(R.string.nav_calendar),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        when (val s = state) {
            CalendarUiState.Loading -> LoadingState(Modifier.height(320.dp))
            CalendarUiState.Error -> ErrorState(stringResource(R.string.state_error_message), onRetry = viewModel::retry)
            is CalendarUiState.Content -> CalendarContent(
                state = s,
                onPrevious = viewModel::previousMonth,
                onNext = viewModel::nextMonth,
                onToday = viewModel::goToToday,
                onSelect = viewModel::selectDay,
                onOpenTransaction = onOpenTransaction,
                onEditWeeklyTarget = onEditWeeklyTarget,
            )
        }
    }
}

@Composable
private fun CalendarContent(
    state: CalendarUiState.Content,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onSelect: (java.time.LocalDate) -> Unit,
    onOpenTransaction: (String) -> Unit,
    onEditWeeklyTarget: () -> Unit,
) {
    val view = state.view
    PockCard(Modifier.fillMaxWidth()) {
        MonthHeader(state, onPrevious, onNext, onToday)
        Spacer(Modifier.height(PockSpacing.sm))
        MonthGrid(view.month, view.today, view.selectedDate, onSelect, Modifier.fillMaxWidth())
    }
    WeeklyCard(view.week, view.currency, view.isCurrentWeek, onEditWeeklyTarget)
    DayDetails(view, onOpenTransaction)
    PockCard(Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.calendar_legend_title),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(PockSpacing.sm))
        CalendarLegend()
    }
    Spacer(Modifier.height(72.dp)) // room for the + button
}

@Composable
private fun ColumnScope.MonthHeader(state: CalendarUiState.Content, onPrevious: () -> Unit, onNext: () -> Unit, onToday: () -> Unit) {
    val month = state.view.month.month
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        IconButton(onClick = onPrevious, enabled = state.canGoPrevious, modifier = Modifier.testTag(CalendarTags.PREVIOUS)) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.calendar_previous_month))
        }
        Text(
            text = DateFormatter.monthYear(month.year, month.monthValue).replaceFirstChar { it.titlecase() },
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .semantics { heading(); liveRegion = LiveRegionMode.Polite }
                .testTag(CalendarTags.MONTH_TITLE),
        )
        IconButton(onClick = onNext, enabled = state.canGoNext, modifier = Modifier.testTag(CalendarTags.NEXT)) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.calendar_next_month))
        }
    }
    if (!state.isShowingToday) {
        PockTextButton(onClick = onToday, modifier = Modifier.align(Alignment.CenterHorizontally).testTag(CalendarTags.TODAY)) {
            Text(stringResource(R.string.calendar_go_to_today))
        }
    }
}

/** R8: planned vs. actual savings for the week of the selected day (R8.6). */
@Composable
private fun WeeklyCard(week: WeekSummary, currency: SupportedCurrency, isCurrentWeek: Boolean, onEdit: () -> Unit) {
    PockCard(Modifier.fillMaxWidth().testTag(CalendarTags.WEEK_CARD), containerColor = PockColors.MintSoft) {
        Text(
            stringResource(R.string.weekly_title),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            stringResource(R.string.weekly_range, DateFormatter.shortDayMonth(week.weekStart), DateFormatter.shortDayMonth(week.weekEnd)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(PockSpacing.sm))
        val target = week.target
        if (target == null) {
            if (isCurrentWeek) {
                EmptyState(
                    emoji = "🎯",
                    title = stringResource(R.string.weekly_none_title),
                    message = stringResource(R.string.weekly_none_message),
                )
                PockSaveButton(
                    text = stringResource(R.string.weekly_set_action),
                    onClick = onEdit,
                    modifier = Modifier.fillMaxWidth().testTag(CalendarTags.WEEK_SET),
                )
            } else {
                Text(stringResource(R.string.weekly_none_other_week), style = MaterialTheme.typography.bodyMedium)
            }
            return@PockCard
        }
        val shownActual = if (week.actual.isNegative) Money.ZERO else week.actual
        PockProgressBar(
            percent = week.progressPercent,
            label = stringResource(R.string.weekly_progress_label),
            valueText = stringResource(R.string.weekly_progress_value, money(shownActual, currency), money(target, currency)),
            modifier = Modifier.testTag(CalendarTags.WEEK_PROGRESS),
        )
        Spacer(Modifier.height(PockSpacing.sm))
        if (week.isReached) {
            IconText(
                Icons.Outlined.CheckCircle,
                stringResource(R.string.weekly_reached),
                iconDescription = stringResource(R.string.weekly_icon_reached),
                modifier = Modifier.testTag(CalendarTags.WEEK_REACHED),
            )
        } else {
            week.remainingToTarget?.let {
                Text(stringResource(R.string.weekly_to_go, money(it, currency)), style = MaterialTheme.typography.titleSmall)
            }
        }
        if (week.isActualNegative) {
            Spacer(Modifier.height(PockSpacing.xs))
            IconText(Icons.Outlined.Info, stringResource(R.string.weekly_negative_note))
        }
        Spacer(Modifier.height(PockSpacing.xs))
        Text(
            stringResource(R.string.weekly_actual_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (isCurrentWeek) {
            Spacer(Modifier.height(PockSpacing.sm))
            PockSecondaryButton(
                text = stringResource(R.string.weekly_edit_action),
                onClick = onEdit,
                modifier = Modifier.fillMaxWidth().testTag(CalendarTags.WEEK_EDIT),
            )
        }
    }
}

/** R9: the selected day's transactions with its daily income and expense totals. */
@Composable
private fun DayDetails(view: CalendarView, onOpenTransaction: (String) -> Unit) {
    val day = view.selectedDay
    val status = day?.status ?: DayStatus.NO_ACTIVITY
    PockCard(Modifier.fillMaxWidth()) {
        Text(
            DateFormatter.fullDate(view.selectedDate),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() }.testTag(CalendarTags.DAY_TITLE),
        )
        if (status != DayStatus.NO_ACTIVITY && status != DayStatus.FUTURE) {
            Spacer(Modifier.height(PockSpacing.xs))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PockSpacing.sm),
                modifier = Modifier.testTag(CalendarTags.DAY_STATUS),
            ) {
                DayStatusMarker(status, size = 20.dp)
                Text(dayStatusLabel(status), style = MaterialTheme.typography.titleSmall)
            }
        }
        if (day != null && day.hasActivity) {
            Spacer(Modifier.height(PockSpacing.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(PockSpacing.md), modifier = Modifier.fillMaxWidth()) {
                Text(
                    stringResource(R.string.calendar_day_income, money(day.income, view.currency)),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f).testTag(CalendarTags.DAY_INCOME),
                )
                Text(
                    stringResource(R.string.calendar_day_expenses, money(day.expenses, view.currency)),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f).testTag(CalendarTags.DAY_EXPENSES),
                )
            }
            if (!day.netSetAside.isZero) {
                Text(
                    stringResource(R.string.calendar_day_set_aside, money(day.netSetAside, view.currency)),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Spacer(Modifier.height(PockSpacing.sm))
        when {
            view.selectedTransactions.isNotEmpty() -> view.selectedTransactions.forEach { item ->
                TransactionRow(item, view.currency.code, onClick = { onOpenTransaction(item.transaction.id) })
            }
            status == DayStatus.FUTURE -> Text(
                stringResource(R.string.calendar_day_future),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag(CalendarTags.DAY_EMPTY),
            )
            else -> EmptyState(
                emoji = "🗓️",
                title = stringResource(R.string.calendar_day_empty_title),
                message = stringResource(R.string.calendar_day_empty_message),
                modifier = Modifier.testTag(CalendarTags.DAY_EMPTY),
            )
        }
    }
}

@Composable
private fun IconText(icon: ImageVector, text: String, modifier: Modifier = Modifier, iconDescription: String? = null) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PockSpacing.sm),
    ) {
        Icon(icon, contentDescription = iconDescription, tint = MaterialTheme.colorScheme.onSurface)
        Text(text, style = MaterialTheme.typography.titleSmall)
    }
}

private fun money(value: Money, currency: SupportedCurrency) = MoneyFormatter.format(value, currency)
