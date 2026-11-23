package com.pockbloom.app.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pockbloom.app.R
import com.pockbloom.app.feature.ComingSoonScreen

@Composable
fun ProfileScreen() = ComingSoonScreen(
    tag = "profile",
    emoji = "🙂",
    title = stringResource(R.string.nav_profile),
    message = stringResource(R.string.coming_soon_profile),
)
