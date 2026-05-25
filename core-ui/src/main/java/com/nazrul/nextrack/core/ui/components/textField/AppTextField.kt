package com.nazrul.nextrack.core.ui.components.textField

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.nazrul.nextrack.core.ui.theme.NexTheme

@Composable
fun AppTextField(
    modifier: Modifier = Modifier,
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    singleLine: Boolean = true,
    brandColor: Color = NexTheme.colors.primary,
    enabled: Boolean = true
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val interactionSource =
        remember { androidx.compose.foundation.interaction.MutableInteractionSource() }

    Column(
        modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
            fontWeight = FontWeight.Medium
        )

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            singleLine = singleLine,
            interactionSource = interactionSource,
            shape = RoundedCornerShape(radius.md),
            keyboardOptions = keyboardOptions,

            placeholder = {
                if (placeholder != null) {
                    Text(
                        placeholder,
                        color = colors.textMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },

            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,

            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium, color = colors.textPrimary
            ),

            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                disabledTextColor = colors.textDisabled,

                focusedContainerColor = colors.surfaceSecondary,
                unfocusedContainerColor = colors.surface.copy(alpha = 0.8f),
                disabledContainerColor = colors.surface.copy(alpha = 0.3f),

                focusedBorderColor = brandColor.copy(alpha = 0.6f),
                unfocusedBorderColor = colors.border.copy(alpha = 0.5f),
                disabledBorderColor = colors.border.copy(alpha = 0.2f),

                cursorColor = brandColor,
                focusedPlaceholderColor = colors.textMuted,
                unfocusedPlaceholderColor = colors.textMuted
            )
        )
    }
}
