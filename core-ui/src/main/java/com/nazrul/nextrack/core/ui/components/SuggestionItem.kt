package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme

data class SuggestionItemData(
    val id: String,
    val title: String,
    val subtitle: String,
    val color: Color
)

@Composable
fun SuggestionItem(
    suggestion: SuggestionItemData,
    onClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors

    Surface(
        onClick = { onClick(suggestion.id) },
        color = Color.Transparent,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(suggestion.color)
            )

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    suggestion.title,
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                if (suggestion.subtitle.isNotBlank()) {
                    Text(
                        suggestion.subtitle,
                        color = colors.textMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

