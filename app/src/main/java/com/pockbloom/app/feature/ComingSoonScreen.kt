package com.pockbloom.app.feature

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.core.designsystem.component.EmptyState

/** Honest placeholder for screens built in later milestones. */
@Composable
fun ComingSoonScreen(
    tag: String,
    emoji: String,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag(TestTags.screen(tag)),
        contentAlignment = Alignment.Center,
    ) {
        EmptyState(emoji = emoji, title = title, message = message)
    }
}
