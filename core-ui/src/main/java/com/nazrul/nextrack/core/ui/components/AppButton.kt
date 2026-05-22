package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.nazrul.nextrack.core.ui.theme.NexTheme

@Composable
fun AppButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = NexTheme.colors.primary,
    contentColor: Color = NexTheme.colors.textOnPrimary,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Button(
        onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onClick() },
        modifier = modifier.height(spacing.buttonHeight),
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = contentColor),
        shape = RoundedCornerShape(radius.sm),
        content = content
    )
}

@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = NexTheme.colors.primary,
    contentColor: Color = NexTheme.colors.textOnPrimary,
    enabled: Boolean = true,
) {
    AppButton(onClick = onClick, modifier = modifier, containerColor = containerColor, contentColor = contentColor, enabled = enabled) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun AppOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(spacing.buttonHeight),
        enabled = enabled,
        shape = RoundedCornerShape(radius.sm),
        border = ButtonDefaults.outlinedButtonBorder(enabled),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = NexTheme.colors.primary)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}
