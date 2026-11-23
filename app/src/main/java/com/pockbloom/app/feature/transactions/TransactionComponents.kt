package com.pockbloom.app.feature.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pockbloom.app.R
import com.pockbloom.app.core.designsystem.PockColors
import com.pockbloom.app.core.designsystem.PockSpacing
import com.pockbloom.app.core.util.DateFormatter
import com.pockbloom.app.core.util.MoneyFormatter
import com.pockbloom.app.domain.model.Category
import com.pockbloom.app.domain.model.TransactionType
import com.pockbloom.app.domain.model.TransactionWithCategory
import com.pockbloom.app.domain.money.AmountError
import com.pockbloom.app.domain.money.Money
import com.pockbloom.app.domain.validation.DateError

/** "+12.00 RON" or "−12.00 RON": the sign and the text carry the meaning, not only the color. */
@Composable
fun signedAmount(type: TransactionType, amount: Money, currencyCode: String): String {
    val formatted = MoneyFormatter.format(amount, currencyCode)
    return when (type) {
        TransactionType.EXPENSE -> stringResource(R.string.amount_expense, formatted)
        TransactionType.INCOME -> stringResource(R.string.amount_income, formatted)
    }
}

@Composable
fun typeLabel(type: TransactionType): String = stringResource(
    when (type) {
        TransactionType.EXPENSE -> R.string.type_expense
        TransactionType.INCOME -> R.string.type_income
    },
)

@Composable
fun categoryLabel(category: Category?): String = when {
    category == null -> "📦"
    category.isArchived -> stringResource(R.string.transaction_category_archived, category.name)
    else -> category.name
}

@Composable
fun TransactionRow(
    item: TransactionWithCategory,
    activeCurrency: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = item.transaction
    val amountText = signedAmount(t.type, t.amount, t.currencyCode)
    val title = categoryLabel(item.category)
    val subtitle = listOfNotNull(t.description, DateFormatter.date(t.occurredDate)).joinToString(" · ")
    val excluded = t.currencyCode != activeCurrency
    val type = typeLabel(t.type)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(vertical = PockSpacing.sm)
            .semantics(mergeDescendants = true) { contentDescription = "$type, $title, $amountText, $subtitle" }
            .testTag("transaction_row_${t.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PockSpacing.md),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(
                    if (t.type == TransactionType.INCOME) PockColors.MintSoft else PockColors.LilacSoft,
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = item.category?.emoji ?: "📦", style = MaterialTheme.typography.titleLarge)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = if (excluded) stringResource(R.string.not_in_totals, subtitle) else subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(text = amountText, style = MaterialTheme.typography.titleSmall)
    }
}

/** Expense / Income switch (product plan §4: "toggle for income"). */
@Composable
fun TransactionTypeSelector(
    selected: TransactionType,
    onSelect: (TransactionType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = listOf(TransactionType.EXPENSE, TransactionType.INCOME)
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        options.forEachIndexed { index, type ->
            SegmentedButton(
                selected = selected == type,
                onClick = { onSelect(type) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = if (type == TransactionType.INCOME) PockColors.MintSoft else PockColors.LilacSoft,
                ),
                modifier = Modifier.testTag("type_${type.name.lowercase()}"),
            ) {
                Text(typeLabel(type))
            }
        }
    }
}

@Composable
fun amountErrorText(error: AmountError): String = stringResource(
    when (error) {
        AmountError.EMPTY -> R.string.error_amount_empty
        AmountError.INVALID_FORMAT -> R.string.error_amount_format
        AmountError.TOO_MANY_DECIMALS -> R.string.error_amount_decimals
        AmountError.NOT_POSITIVE -> R.string.error_amount_not_positive
        AmountError.TOO_LARGE -> R.string.error_amount_too_large
    },
)

@Composable
fun dateErrorText(error: DateError): String = stringResource(
    when (error) {
        DateError.IN_FUTURE -> R.string.error_date_future
        DateError.TOO_EARLY -> R.string.error_date_too_early
    },
)
