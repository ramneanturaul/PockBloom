package com.pockbloom.app.feature.rewards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pockbloom.app.R
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.core.designsystem.PockColors
import com.pockbloom.app.core.designsystem.PockSpacing
import com.pockbloom.app.core.designsystem.component.ErrorState
import com.pockbloom.app.core.designsystem.component.LoadingState
import com.pockbloom.app.core.designsystem.component.PockCard
import com.pockbloom.app.core.util.DateFormatter
import com.pockbloom.app.di.appContainer
import com.pockbloom.app.domain.usecase.RewardsOverview
import java.text.NumberFormat

/** Rewards tab: streak with check-in, virtual coins, badges and recent rewards (FINANCIAL_RULES R10). */
@Composable
fun RewardsScreen() {
    val container = appContainer()
    val viewModel: RewardsViewModel = viewModel { RewardsViewModel(container.observeRewards, container.gamification) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val checkIn by viewModel.checkIn.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PockSpacing.screenHorizontal, vertical = PockSpacing.md)
            .testTag(TestTags.screen("rewards")),
        verticalArrangement = Arrangement.spacedBy(PockSpacing.md),
    ) {
        Text(stringResource(R.string.rewards_title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        when (val s = state) {
            RewardsUiState.Loading -> LoadingState(Modifier.height(240.dp))
            RewardsUiState.Error -> ErrorState(stringResource(R.string.state_error_message), onRetry = viewModel::retry)
            is RewardsUiState.Content -> RewardsContent(s.overview, checkIn, viewModel::checkIn)
        }
        Spacer(Modifier.height(72.dp)) // room for the + button
    }
}

@Composable
private fun RewardsContent(overview: RewardsOverview, checkIn: CheckInUiState, onCheckIn: () -> Unit) {
    StreakCard(overview.streak, checkIn, onCheckIn)
    Text(stringResource(R.string.streak_how), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

    PockCard(Modifier.fillMaxWidth().testTag("coins_card"), containerColor = PockColors.MintSoft) {
        Text(stringResource(R.string.rewards_coins_label), style = MaterialTheme.typography.titleSmall)
        Text(
            "🪙 " + stringResource(R.string.rewards_coins, NumberFormat.getIntegerInstance().format(overview.coins)),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.testTag("coins_total"),
        )
        Text(stringResource(R.string.rewards_coins_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    Text(stringResource(R.string.rewards_badges), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
    PockCard(Modifier.fillMaxWidth()) {
        overview.badges.forEachIndexed { index, badge ->
            if (index > 0) HorizontalDivider(Modifier.padding(vertical = PockSpacing.sm), color = PockColors.Outline)
            BadgeRow(badge)
        }
    }

    Text(stringResource(R.string.rewards_history), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
    PockCard(Modifier.fillMaxWidth().testTag("rewards_history")) {
        if (overview.rewards.isEmpty()) {
            Text(stringResource(R.string.rewards_history_empty), style = MaterialTheme.typography.bodyMedium)
        } else {
            overview.rewards.take(MAX_HISTORY).forEach { reward ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = PockSpacing.xs)) {
                    Column(Modifier.weight(1f)) {
                        Text(rewardLabel(reward.key), style = MaterialTheme.typography.titleSmall)
                        Text(DateFormatter.dateTime(reward.earnedAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(pluralStringResource(R.plurals.rewards_entry, reward.coins, reward.coins), style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

private const val MAX_HISTORY = 15
