package com.pockbloom.app.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.pockbloom.app.R
import com.pockbloom.app.core.common.TestTags
import com.pockbloom.app.core.designsystem.PockSpacing
import com.pockbloom.app.core.designsystem.component.PockCard
import com.pockbloom.app.core.designsystem.component.PockTopBar

/** What PockBloom does and doesn't do with your data (DECISIONS C8, D5.10). Information only. */
@Composable
fun PrivacyScreen(onClose: () -> Unit) {
    Column(Modifier.fillMaxSize().testTag(TestTags.screen("privacy"))) {
        PockTopBar(title = stringResource(R.string.profile_privacy), onBack = onClose)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = PockSpacing.screenHorizontal, vertical = PockSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(PockSpacing.md),
        ) {
            listOf(
                R.string.privacy_local_title to R.string.privacy_local,
                R.string.privacy_no_bank_title to R.string.privacy_no_bank,
                R.string.privacy_no_tracking_title to R.string.privacy_no_tracking,
                R.string.privacy_photos_title to R.string.privacy_photos,
                R.string.privacy_backup_title to R.string.privacy_backup,
                R.string.privacy_delete_title to R.string.privacy_delete,
            ).forEach { (title, body) ->
                PockCard(Modifier.fillMaxWidth()) {
                    Text(stringResource(title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
                    Text(stringResource(body), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
