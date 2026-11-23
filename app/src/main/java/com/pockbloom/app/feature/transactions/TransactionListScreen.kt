package com.pockbloom.app.feature.transactions

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pockbloom.app.R
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.core.designsystem.PockSpacing
import com.pockbloom.app.core.designsystem.component.EmptyState
import com.pockbloom.app.core.designsystem.component.ErrorState
import com.pockbloom.app.core.designsystem.component.LoadingState
import com.pockbloom.app.core.designsystem.component.PockTopBar
import com.pockbloom.app.core.util.DateFormatter
import com.pockbloom.app.core.util.MoneyFormatter
import com.pockbloom.app.di.appContainer
import com.pockbloom.app.domain.model.TransactionType

@Composable
fun TransactionListScreen(onOpen: (String) -> Unit, onClose: () -> Unit) {
    val container = appContainer()
    val viewModel: TransactionListViewModel = viewModel {
        TransactionListViewModel(
            container.transactionRepository, container.categoryRepository,
            container.userSettingsRepository, container.clock.clock,
        )
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().testTag(TestTags.screen("transactions"))) {
        PockTopBar(title = stringResource(R.string.transactions_title), onBack = onClose)
        when (val s = state) {
            TransactionListUiState.Loading -> LoadingState()
            TransactionListUiState.Error -> ErrorState(stringResource(R.string.state_error_message), onRetry = onClose)
            is TransactionListUiState.Content -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = PockSpacing.screenHorizontal, vertical = PockSpacing.sm,
                ),
            ) {
                item { Filters(s, viewModel) }
                item {
                    Text(
                        stringResource(
                            R.string.transactions_totals,
                            MoneyFormatter.format(s.income, s.activeCurrency),
                            MoneyFormatter.format(s.expenses, s.activeCurrency),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = PockSpacing.sm).testTag("list_totals"),
                    )
                }
                if (s.groups.isEmpty()) {
                    item {
                        EmptyState(
                            emoji = "🗂️",
                            title = stringResource(R.string.transactions_empty_title),
                            message = stringResource(R.string.transactions_empty_message),
                        )
                    }
                }
                s.groups.forEach { group ->
                    item(key = group.date.toString()) {
                        Text(
                            DateFormatter.date(group.date),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(top = PockSpacing.md).semantics { heading() },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    items(group.items, key = { it.transaction.id }) { item ->
                        TransactionRow(item, s.activeCurrency, onClick = { onOpen(item.transaction.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun Filters(s: TransactionListUiState.Content, viewModel: TransactionListViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(PockSpacing.xs)) {
        FilterRow(stringResource(R.string.filter_type)) {
            Chip(stringResource(R.string.type_all), s.filter.type == null, "filter_type_all") { viewModel.setType(null) }
            Chip(typeLabel(TransactionType.EXPENSE), s.filter.type == TransactionType.EXPENSE, "filter_type_expense") {
                viewModel.setType(TransactionType.EXPENSE)
            }
            Chip(typeLabel(TransactionType.INCOME), s.filter.type == TransactionType.INCOME, "filter_type_income") {
                viewModel.setType(TransactionType.INCOME)
            }
        }
        FilterRow(stringResource(R.string.filter_period)) {
            PeriodFilter.entries.forEach { period ->
                Chip(periodLabel(period), s.filter.period == period, "filter_period_${period.name.lowercase()}") {
                    viewModel.setPeriod(period)
                }
            }
        }
        FilterRow(stringResource(R.string.filter_category)) {
            Chip(stringResource(R.string.filter_all_categories), s.filter.categoryId == null, "filter_category_all") {
                viewModel.setCategory(null)
            }
            s.categories.forEach { c ->
                Chip("${c.emoji} ${categoryLabel(c)}", s.filter.categoryId == c.id, "filter_category_${c.id}") {
                    viewModel.setCategory(c.id)
                }
            }
        }
    }
}

@Composable
private fun FilterRow(label: String, content: @Composable () -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(PockSpacing.sm),
        ) { content() }
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(text) }, modifier = Modifier.testTag(tag))
}

@Composable
private fun periodLabel(period: PeriodFilter): String = stringResource(
    when (period) {
        PeriodFilter.THIS_MONTH -> R.string.period_this_month
        PeriodFilter.LAST_MONTH -> R.string.period_last_month
        PeriodFilter.THIS_YEAR -> R.string.period_this_year
        PeriodFilter.ALL_TIME -> R.string.period_all_time
    },
)
