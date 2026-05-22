package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme

@Composable
fun AppFAB(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Default.Add,
    label: String? = null,
    contentDescription: String? = label
) {
    val haptic = LocalHapticFeedback.current
    val colors = NexTheme.colors
    val onPress = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onClick()
    }

    if (label != null) {
        ExtendedFloatingActionButton(
            onClick = onPress,
            modifier = modifier,
            containerColor = colors.primary,
            contentColor = Color.White,
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(icon, contentDescription, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, fontWeight = FontWeight.Medium, style = androidx.compose.material3.MaterialTheme.typography.labelMedium)
        }
    } else {
        FloatingActionButton(
            onClick = onPress,
            modifier = modifier.size(48.dp),
            containerColor = colors.primary,
            contentColor = Color.White,
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(icon, contentDescription, modifier = Modifier.size(18.dp))
        }
    }
}
