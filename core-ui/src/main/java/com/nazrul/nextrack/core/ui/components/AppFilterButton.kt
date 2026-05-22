package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.*

@Composable
fun AppFilterButton(
    onClick: () -> Unit,
    isActive: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (isActive) colors.primary.copy(alpha = 0.5f) else colors.border),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = if (isActive) colors.primary else colors.textSecondary),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Icon(Icons.Default.FilterList, null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Filter", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium)
    }
}
