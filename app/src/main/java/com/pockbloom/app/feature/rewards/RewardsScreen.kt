package com.pockbloom.app.feature.rewards

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pockbloom.app.R
import com.pockbloom.app.feature.ComingSoonScreen

@Composable
fun RewardsScreen() = ComingSoonScreen(
    tag = "rewards",
    emoji = "🏅",
    title = stringResource(R.string.nav_rewards),
    message = stringResource(R.string.coming_soon_rewards),
)
