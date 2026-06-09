package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.nazrul.nextrack.core.ui.theme.NexTheme

@Composable
fun SectionHeader(
    title: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}
) {
    val colors = NexTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )
        if (action != null) TextButton(onClick = onAction) {
            Text(
                action, fontWeight = FontWeight.SemiBold
            )
        }
    }
}

