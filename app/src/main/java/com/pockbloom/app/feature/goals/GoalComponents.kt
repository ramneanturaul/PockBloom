package com.pockbloom.app.feature.goals

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.pockbloom.app.R
import com.pockbloom.app.core.designsystem.PockColors
import com.pockbloom.app.core.designsystem.PockSpacing
import com.pockbloom.app.core.designsystem.component.PockCard
import com.pockbloom.app.core.designsystem.component.PockProgressBar
import com.pockbloom.app.core.util.MoneyFormatter
import com.pockbloom.app.di.appContainer
import com.pockbloom.app.domain.calculation.GoalProgress
import com.pockbloom.app.domain.calculation.LedgerError
import com.pockbloom.app.domain.validation.GoalDateError
import com.pockbloom.app.domain.validation.GoalTitleError

private sealed interface ImageLoad {
    data object Loading : ImageLoad
    data object None : ImageLoad
    data object Missing : ImageLoad
    data class Loaded(val bitmap: ImageBitmap) : ImageLoad
}

/**
 * A goal's photo. It gets more colorful and brighter as the goal fills up (product plan §2.2);
 * the progress is always shown as text next to it too. A missing file shows a placeholder.
 */
@Composable
fun GoalImage(
    path: String?,
    title: String,
    progressPercent: Int,
    height: Dp,
    modifier: Modifier = Modifier,
    maxSidePx: Int = 720,
) {
    val store = appContainer().goalImageStore
    val load by produceState<ImageLoad>(ImageLoad.Loading, path) {
        value = when (path) {
            null -> ImageLoad.None
            else -> store.loadForDisplay(path, maxSidePx)?.let { ImageLoad.Loaded(it.asImageBitmap()) } ?: ImageLoad.Missing
        }
    }
    val shape = MaterialTheme.shapes.medium
    val boxModifier = modifier.fillMaxWidth().height(height).clip(shape)
    when (val l = load) {
        is ImageLoad.Loaded -> Image(
            bitmap = l.bitmap,
            contentDescription = stringResource(R.string.goal_image_description, title),
            contentScale = ContentScale.Crop,
            colorFilter = ColorFilter.colorMatrix(bloomMatrix(progressPercent)),
            modifier = boxModifier.testTag("goal_image"),
        )
        else -> {
            val description = when (l) {
                ImageLoad.Missing -> stringResource(R.string.goal_image_missing, title)
                else -> stringResource(R.string.goal_image_none, title)
            }
            Box(
                modifier = boxModifier
                    .background(Brush.linearGradient(listOf(PockColors.LilacSoft, PockColors.MintSoft)))
                    .semantics { contentDescription = description }
                    .testTag(if (l == ImageLoad.Missing) "goal_image_missing" else "goal_image_placeholder"),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (l == ImageLoad.Missing) "🖼️" else "🌸", style = MaterialTheme.typography.displaySmall)
            }
        }
    }
}

/** 0% → muted (35% saturation, 80% brightness); 100% → the original photo. */
private fun bloomMatrix(percent: Int): ColorMatrix {
    val p = percent.coerceIn(0, 100) / 100f
    val saturation = ColorMatrix().apply { setToSaturation(0.35f + 0.65f * p) }
    val brightness = 0.8f + 0.2f * p
    saturation.timesAssign(ColorMatrix().apply { setToScale(brightness, brightness, brightness, 1f) })
    return saturation
}

/** One tile on the Vision Board. */
@Composable
fun GoalCard(progress: GoalProgress, onClick: () -> Unit, imageHeight: Dp, modifier: Modifier = Modifier) {
    val goal = progress.goal
    PockCard(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag("goal_card_${goal.id}"),
    ) {
        GoalImage(goal.imagePath, goal.title, progress.percent, imageHeight)
        Spacer(Modifier.height(PockSpacing.sm))
        Text(goal.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(PockSpacing.xs))
        PockProgressBar(
            percent = progress.percent,
            label = stringResource(R.string.goal_progress_label),
            valueText = goalProgressText(progress),
        )
        if (progress.isCompleted) {
            Spacer(Modifier.height(PockSpacing.xs))
            CompletedLabel()
        }
    }
}

@Composable
fun goalProgressText(progress: GoalProgress): String {
    val code = progress.goal.currencyCode
    return stringResource(R.string.goal_progress, MoneyFormatter.format(progress.saved, code), MoneyFormatter.format(progress.goal.target, code))
}

/** R7.8 status as icon + text, never color alone. */
@Composable
fun CompletedLabel(modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(PockSpacing.xs)) {
        Icon(Icons.Outlined.CheckCircle, contentDescription = stringResource(R.string.goal_status_icon_completed), tint = MaterialTheme.colorScheme.onSurface)
        Text(stringResource(R.string.goal_status_completed), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun ledgerErrorText(error: LedgerError): String = stringResource(
    when (error) {
        LedgerError.GOAL_NOT_FOUND -> R.string.error_ledger_not_found
        LedgerError.CURRENCY_MISMATCH -> R.string.error_ledger_currency
        LedgerError.NO_FREE_BALANCE -> R.string.error_ledger_no_free
        LedgerError.MORE_THAN_FREE_BALANCE -> R.string.error_ledger_more_than_free
        LedgerError.GOAL_ALREADY_COMPLETE -> R.string.error_ledger_complete
        LedgerError.MORE_THAN_REMAINING -> R.string.error_ledger_more_than_remaining
        LedgerError.NOTHING_SAVED -> R.string.error_ledger_nothing_saved
        LedgerError.MORE_THAN_SAVED -> R.string.error_ledger_more_than_saved
        LedgerError.NOT_REVERSIBLE -> R.string.error_ledger_not_reversible
        LedgerError.ALREADY_REVERSED -> R.string.error_ledger_already_reversed
        LedgerError.REVERSAL_EXCEEDS_SAVED -> R.string.error_ledger_reversal_too_big
    },
)

@Composable
fun goalTitleErrorText(error: GoalTitleError): String = stringResource(
    when (error) {
        GoalTitleError.EMPTY -> R.string.error_goal_title_empty
        GoalTitleError.TOO_LONG -> R.string.error_goal_title_too_long
    },
)

@Composable
fun goalDateErrorText(error: GoalDateError): String = when (error) {
    GoalDateError.IN_PAST -> stringResource(R.string.error_goal_date_past)
}

/** Centered message for a goal that was deleted meanwhile. */
@Composable
fun GoalNotFound(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(stringResource(R.string.goal_not_found), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.testTag("goal_not_found"))
    }
}
