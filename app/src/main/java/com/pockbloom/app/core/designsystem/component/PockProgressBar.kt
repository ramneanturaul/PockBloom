package com.pockbloom.app.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.pockbloom.app.core.designsystem.PockSpacing

/**
 * Progress bar that always shows its value as text too, never by color alone.
 * @param percent 0–100, already calculated by domain code.
 */
@Composable
fun PockProgressBar(
    percent: Int,
    label: String,
    valueText: String,
    modifier: Modifier = Modifier,
) {
    val clamped = percent.coerceIn(0, 100)
    Column(modifier = modifier.clearAndSetSemantics { contentDescription = "$label, $valueText, $clamped%" }) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(text = label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(text = "$clamped%", style = MaterialTheme.typography.titleSmall)
        }
        Spacer(Modifier.height(PockSpacing.xs))
        LinearProgressIndicator(
            progress = { clamped / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50)),
            color = MaterialTheme.colorScheme.secondary,
            trackColor = MaterialTheme.colorScheme.outlineVariant,
            drawStopIndicator = {},
            gapSize = 0.dp,
        )
        Spacer(Modifier.height(PockSpacing.xs))
        Text(text = valueText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
