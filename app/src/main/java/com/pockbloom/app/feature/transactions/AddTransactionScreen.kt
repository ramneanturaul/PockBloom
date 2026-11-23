package com.pockbloom.app.feature.transactions

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.pockbloom.app.R
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.core.designsystem.PockSpacing
import com.pockbloom.app.core.designsystem.component.EmptyState
import com.pockbloom.app.core.designsystem.component.PockSecondaryButton

/** M1 placeholder. The real add/edit form arrives in M2. */
@Composable
fun AddTransactionScreen(onClose: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(PockSpacing.lg)
            .testTag(TestTags.screen("add_transaction")),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EmptyState(
            emoji = "➕",
            title = stringResource(R.string.add_transaction_title),
            message = stringResource(R.string.coming_soon_add_transaction),
        )
        PockSecondaryButton(text = stringResource(R.string.action_back), onClick = onClose)
    }
}
