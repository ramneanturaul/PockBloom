package com.pockbloom.app.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pockbloom.app.R
import com.pockbloom.app.core.designsystem.PockColors
import com.pockbloom.app.core.designsystem.PockSpacing
import com.pockbloom.app.core.util.DateFormatter
import com.pockbloom.app.domain.calculation.CalendarCalculator
import com.pockbloom.app.domain.calculation.CalendarMonth
import com.pockbloom.app.domain.calculation.DayStatus
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle

object CalendarTags {
    const val PREVIOUS = "calendar_previous"
    const val NEXT = "calendar_next"
    const val TODAY = "calendar_today_button"
    const val MONTH_TITLE = "calendar_month_title"
    const val DAY_TITLE = "calendar_day_title"
    const val DAY_STATUS = "calendar_day_status"
    const val DAY_INCOME = "calendar_day_income"
    const val DAY_EXPENSES = "calendar_day_expenses"
    const val DAY_EMPTY = "calendar_day_empty"
    const val WEEK_CARD = "weekly_card"
    const val WEEK_PROGRESS = "weekly_progress"
    const val WEEK_SET = "weekly_set_button"
    const val WEEK_EDIT = "weekly_edit_button"
    const val WEEK_REACHED = "weekly_reached"
    fun day(date: LocalDate) = "calendar_day_$date"
}

/** The text that always accompanies a status marker (R9: never color alone). */
@Composable
fun dayStatusLabel(status: DayStatus): String = stringResource(
    when (status) {
        DayStatus.ON_TRACK -> R.string.status_on_track
        DayStatus.NEAR_LIMIT -> R.string.status_near_limit
        DayStatus.OVER_PLAN -> R.string.status_over_plan
        DayStatus.SAVED -> R.string.status_saved
        DayStatus.NO_BUDGET -> R.string.status_no_budget
        DayStatus.NO_ACTIVITY -> R.string.status_no_activity
        DayStatus.FUTURE -> R.string.status_future
    },
)

private data class MarkerStyle(val color: Color, val icon: ImageVector)

private fun markerStyle(status: DayStatus): MarkerStyle? = when (status) {
    DayStatus.ON_TRACK -> MarkerStyle(PockColors.FreshMint, Icons.Filled.Check)
    DayStatus.NEAR_LIMIT -> MarkerStyle(PockColors.BloomLilac, Icons.Filled.PriorityHigh)
    DayStatus.OVER_PLAN -> MarkerStyle(PockColors.Coral, Icons.Filled.ArrowUpward)
    else -> null
}

/**
 * Small status marker: a colored dot **with** an icon shape, so the status can be told apart without
 * color. Decorative: the surrounding element carries the text label.
 */
@Composable
fun DayStatusMarker(status: DayStatus, modifier: Modifier = Modifier, size: Dp = 16.dp) {
    val style = markerStyle(status)
    when {
        style != null -> Box(
            modifier = modifier.size(size).background(style.color, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(style.icon, contentDescription = null, tint = PockColors.DeepPlum, modifier = Modifier.size(size * 0.75f))
        }
        status == DayStatus.SAVED -> Box(modifier.size(size), contentAlignment = Alignment.Center) {
            // Fixed size: the marker sits in a fixed-size slot, and the text label carries the meaning.
            val emojiSize = with(LocalDensity.current) { (size * 0.85f).toSp() }
            Text("🌱", fontSize = emojiSize, lineHeight = emojiSize, maxLines = 1)
        }
        status == DayStatus.NO_BUDGET -> Box(modifier.size(size), contentAlignment = Alignment.Center) {
            Box(Modifier.size(size / 2).background(PockColors.DeepPlum, CircleShape))
        }
        else -> Spacer(modifier.size(size))
    }
}

/** Monday-first month grid (R3.4). Each day is one accessible, selectable element. */
@Composable
fun MonthGrid(
    month: CalendarMonth,
    today: LocalDate,
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    // With very large text, short names ("Wed") no longer fit a seventh of the screen; use narrow ones ("W").
    val dayNameStyle = if (LocalDensity.current.fontScale >= 1.5f) TextStyle.NARROW else TextStyle.SHORT
    Column(modifier, verticalArrangement = Arrangement.spacedBy(PockSpacing.xs)) {
        Row(Modifier.fillMaxWidth().clearAndSetSemantics { }) {
            DayOfWeek.entries.forEach { day ->
                Text(
                    text = day.getDisplayName(dayNameStyle, locale),
                    maxLines = 1,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        CalendarCalculator.gridCells(month.month).chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    if (date == null) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        val status = month.day(date)?.status ?: DayStatus.NO_ACTIVITY
                        DayCell(
                            date = date,
                            status = status,
                            isToday = date == today,
                            isSelected = date == selected,
                            onClick = { onSelect(date) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    status: DayStatus,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val parts = buildList {
        add(DateFormatter.fullDate(date))
        add(dayStatusLabel(status))
        if (isToday) add(stringResource(R.string.calendar_today))
    }
    val description = parts.joinToString(", ")
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .selectable(selected = isSelected, onClick = onClick, role = Role.Button)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .testTag(CalendarTags.day(date))
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Grows with the system font size so two-digit days still fit (capped to the column width).
        val circleSize = with(LocalDensity.current) {
            (MaterialTheme.typography.bodyMedium.fontSize * 1.9f).toDp().coerceIn(34.dp, 52.dp)
        }
        val circle = Modifier
            .size(circleSize)
            .then(
                when {
                    isSelected -> Modifier.background(MaterialTheme.colorScheme.primary, CircleShape)
                    isToday -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    else -> Modifier
                },
            )
        Box(circle, contentAlignment = Alignment.Center) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
        DayStatusMarker(status, Modifier.padding(top = 2.dp), size = 14.dp)
    }
}

/** Explains every marker in words (R9: never color alone). */
@Composable
fun CalendarLegend(modifier: Modifier = Modifier) {
    val items = listOf(
        DayStatus.ON_TRACK to R.string.calendar_legend_on_track,
        DayStatus.NEAR_LIMIT to R.string.calendar_legend_near_limit,
        DayStatus.OVER_PLAN to R.string.calendar_legend_over_plan,
        DayStatus.SAVED to R.string.calendar_legend_saved,
        DayStatus.NO_BUDGET to R.string.calendar_legend_no_budget,
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(PockSpacing.sm)) {
        items.forEach { (status, text) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(PockSpacing.sm)) {
                DayStatusMarker(status, size = 20.dp)
                Text(stringResource(text), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
