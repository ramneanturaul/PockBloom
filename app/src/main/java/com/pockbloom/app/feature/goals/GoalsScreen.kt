package com.pockbloom.app.feature.goals

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pockbloom.app.R
import com.pockbloom.app.feature.ComingSoonScreen

@Composable
fun GoalsScreen() = ComingSoonScreen(
    tag = "goals",
    emoji = "🎯",
    title = stringResource(R.string.vision_board_title),
    message = stringResource(R.string.coming_soon_goals),
)
