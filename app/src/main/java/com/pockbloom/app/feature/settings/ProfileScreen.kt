package com.pockbloom.app.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pockbloom.app.R
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.core.designsystem.PockSpacing
import com.pockbloom.app.core.designsystem.component.PockCard

/** Temporary profile: the money settings M2 needs. Full settings arrive in M6. */
@Composable
fun ProfileScreen(onBudget: () -> Unit, onCategories: () -> Unit, onTransactions: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PockSpacing.screenHorizontal, vertical = PockSpacing.md)
            .testTag(TestTags.screen("profile")),
        verticalArrangement = Arrangement.spacedBy(PockSpacing.md),
    ) {
        Text(stringResource(R.string.profile_title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        PockCard(Modifier.fillMaxWidth()) {
            MenuRow(Icons.Outlined.Savings, stringResource(R.string.profile_budget), stringResource(R.string.profile_budget_subtitle), "profile_budget", onBudget)
            MenuRow(Icons.Outlined.Category, stringResource(R.string.profile_categories), stringResource(R.string.profile_categories_subtitle), "profile_categories", onCategories)
            MenuRow(Icons.AutoMirrored.Outlined.ReceiptLong, stringResource(R.string.profile_transactions), stringResource(R.string.profile_transactions_subtitle), "profile_transactions", onTransactions)
        }
        Text(
            stringResource(R.string.coming_soon_profile_more),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MenuRow(icon: ImageVector, title: String, subtitle: String, tag: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = PockSpacing.sm)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PockSpacing.md),
    ) {
        Icon(icon, contentDescription = null)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
}
