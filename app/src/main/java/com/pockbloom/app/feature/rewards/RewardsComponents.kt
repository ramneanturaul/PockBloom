package com.pockbloom.app.feature.rewards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.pockbloom.app.R
import com.pockbloom.app.core.designsystem.PockColors
import com.pockbloom.app.core.designsystem.PockSpacing
import com.pockbloom.app.core.designsystem.component.PockCard
import com.pockbloom.app.core.designsystem.component.PockSaveButton
import com.pockbloom.app.domain.calculation.StreakSummary
import com.pockbloom.app.domain.model.Badge
import com.pockbloom.app.domain.usecase.BadgeStatus

/**
 * Current streak with the daily check-in (R10.1, R10.3, R10.7). Shown on the dashboard and on Rewards.
 * The streak is always written as text; the check-in state has an icon plus text.
 */
@Composable
fun StreakCard(
    streak: StreakSummary,
    checkIn: CheckInUiState,
    onCheckIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PockCard(modifier.fillMaxWidth().testTag("streak_card"), containerColor = PockColors.LilacSoft) {
        Text(stringResource(R.string.streak_title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
        val a11y = pluralStringResource(R.plurals.streak_days_a11y, streak.current, streak.current)
        Text(
            text = if (streak.current > 0) "🌱 " + stringResource(R.string.streak_days, streak.current) else stringResource(R.string.streak_zero),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.testTag("streak_current").clearAndSetSemantics { contentDescription = a11y },
        )
        if (streak.longest > 0) {
            Text(
                pluralStringResource(R.plurals.streak_longest, streak.longest, streak.longest),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("streak_longest"),
            )
        }
        if (streak.isBroken) {
            Spacer(Modifier.height(PockSpacing.sm))
            Text(stringResource(R.string.streak_broken), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("streak_broken"))
        }
        Spacer(Modifier.height(PockSpacing.md))
        if (streak.isTodayQualified) {
            val done = stringResource(R.string.checkin_done_a11y)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PockSpacing.sm),
                modifier = Modifier.testTag("checkin_done").semantics(mergeDescendants = true) { contentDescription = done },
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                Text(stringResource(R.string.checkin_done), style = MaterialTheme.typography.titleSmall)
            }
        } else {
            if (!streak.isBroken) {
                Text(stringResource(R.string.streak_keep_going), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(PockSpacing.sm))
            }
            Text(stringResource(R.string.checkin_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            PockSaveButton(
                text = stringResource(R.string.checkin_action),
                onClick = onCheckIn,
                enabled = !checkIn.isSaving,
                modifier = Modifier.fillMaxWidth().testTag("checkin_button"),
            )
        }
        checkIn.earnedCoins?.let {
            Spacer(Modifier.height(PockSpacing.sm))
            Text(
                pluralStringResource(R.plurals.checkin_success, it, it),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("checkin_success").semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        if (checkIn.failed) {
            Spacer(Modifier.height(PockSpacing.sm))
            Text(
                stringResource(R.string.checkin_failed),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("checkin_failed").semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/** One badge: emoji, name, how to earn it and "Earned"/"Not yet" as text (never by look alone). */
@Composable
fun BadgeRow(status: BadgeStatus, modifier: Modifier = Modifier) {
    val name = stringResource(status.badge.nameRes())
    val description = stringResource(status.badge.descriptionRes())
    val a11y = stringResource(if (status.isEarned) R.string.rewards_badge_a11y_earned else R.string.rewards_badge_a11y_locked, name, description)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PockSpacing.md),
        modifier = modifier
            .fillMaxWidth()
            .testTag("badge_${status.badge.id}")
            .clearAndSetSemantics { contentDescription = a11y },
    ) {
        Text(status.badge.emoji(), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.alpha(if (status.isEarned) 1f else 0.35f))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleSmall)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            stringResource(if (status.isEarned) R.string.rewards_badge_earned else R.string.rewards_badge_locked),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

fun Badge.emoji(): String = when (this) {
    Badge.FIRST_STEP -> "👣"
    Badge.DREAMER -> "💭"
    Badge.STREAK_3 -> "🌱"
    Badge.STREAK_7 -> "🌷"
    Badge.STREAK_30 -> "🌳"
    Badge.GOAL_GETTER -> "🏆"
    Badge.WEEKLY_SAVER -> "🪴"
}

fun Badge.nameRes(): Int = when (this) {
    Badge.FIRST_STEP -> R.string.badge_first_step
    Badge.DREAMER -> R.string.badge_dreamer
    Badge.STREAK_3 -> R.string.badge_streak_3
    Badge.STREAK_7 -> R.string.badge_streak_7
    Badge.STREAK_30 -> R.string.badge_streak_30
    Badge.GOAL_GETTER -> R.string.badge_goal_getter
    Badge.WEEKLY_SAVER -> R.string.badge_weekly_saver
}

fun Badge.descriptionRes(): Int = when (this) {
    Badge.FIRST_STEP -> R.string.badge_first_step_desc
    Badge.DREAMER -> R.string.badge_dreamer_desc
    Badge.STREAK_3 -> R.string.badge_streak_3_desc
    Badge.STREAK_7 -> R.string.badge_streak_7_desc
    Badge.STREAK_30 -> R.string.badge_streak_30_desc
    Badge.GOAL_GETTER -> R.string.badge_goal_getter_desc
    Badge.WEEKLY_SAVER -> R.string.badge_weekly_saver_desc
}

/** A readable label for a reward key (R10.9). */
@Composable
fun rewardLabel(key: String): String {
    val parts = key.split(":")
    return when (parts.first()) {
        "daily" -> stringResource(R.string.reward_daily)
        "streak" -> parts.getOrNull(1)?.toIntOrNull()?.let { stringResource(R.string.reward_streak, it) } ?: stringResource(R.string.reward_other)
        "first_transaction" -> stringResource(R.string.reward_first_transaction)
        "first_goal" -> stringResource(R.string.reward_first_goal)
        "goal_completed" -> stringResource(R.string.reward_goal_completed)
        "weekly_target" -> stringResource(R.string.reward_weekly_target)
        else -> stringResource(R.string.reward_other)
    }
}
