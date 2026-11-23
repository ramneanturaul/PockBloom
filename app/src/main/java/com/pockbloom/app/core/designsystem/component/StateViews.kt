package com.pockbloom.app.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.style.TextAlign
import com.pockbloom.app.R
import com.pockbloom.app.core.designsystem.PockSpacing

/** Friendly empty state: emoji illustration, title, message and optional action. */
@Composable
fun EmptyState(
    emoji: String,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(PockSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = emoji, style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(PockSpacing.md))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(PockSpacing.sm))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionText != null && onAction != null) {
            Spacer(Modifier.height(PockSpacing.lg))
            PockPrimaryButton(text = actionText, onClick = onAction)
        }
    }
}

@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.state_loading)
    Box(modifier = modifier.fillMaxSize().testTag("loading"), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(PockSpacing.sm))
            Text(text = description, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Error state with a calm message and a retry action. */
@Composable
fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmptyState(
        emoji = "🌧️",
        title = stringResource(R.string.state_error_title),
        message = message,
        actionText = stringResource(R.string.action_try_again),
        onAction = onRetry,
        modifier = modifier,
    )
}

/** R13.3: always visible in demo mode, so sample data is never mistaken for real data. */
@Composable
fun DemoModeBanner(modifier: Modifier = Modifier) {
    com.pockbloom.app.core.designsystem.component.PockCard(
        modifier.fillMaxWidth().testTag("demo_banner"),
        containerColor = com.pockbloom.app.core.designsystem.PockColors.CoralSoft,
    ) {
        Text(text = stringResource(R.string.demo_banner_title), style = MaterialTheme.typography.titleSmall)
        Text(text = stringResource(R.string.demo_banner_message), style = MaterialTheme.typography.bodyMedium)
    }
}
