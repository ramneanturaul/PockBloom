package com.pockbloom.app.feature.calendar

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pockbloom.app.R
import com.pockbloom.app.feature.ComingSoonScreen

@Composable
fun CalendarScreen() = ComingSoonScreen(
    tag = "calendar",
    emoji = "📅",
    title = stringResource(R.string.nav_calendar),
    message = stringResource(R.string.coming_soon_calendar),
)
