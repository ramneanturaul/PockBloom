package com.pockbloom.app.feature.dashboard

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pockbloom.app.R
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.core.designsystem.PockColors
import com.pockbloom.app.core.designsystem.PockSpacing
import com.pockbloom.app.core.designsystem.component.EmptyState
import com.pockbloom.app.core.designsystem.component.PockCard

/** M1 placeholder for the dashboard. Real figures from persisted data arrive in M2; nothing is hardcoded. */
@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PockSpacing.screenHorizontal, vertical = PockSpacing.md)
            .testTag(TestTags.screen("home")),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(R.drawable.pockbloom_logo),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier.widthIn(max = 220.dp).fillMaxWidth(),
        )
        Spacer(Modifier.height(PockSpacing.sm))
        Text(
            text = stringResource(R.string.tagline_secondary),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(PockSpacing.lg))
        PockCard(modifier = Modifier.fillMaxWidth(), containerColor = PockColors.MintSoft) {
            EmptyState(
                emoji = "🌱",
                title = stringResource(R.string.home_placeholder_title),
                message = stringResource(R.string.home_placeholder_message),
            )
        }
    }
}
