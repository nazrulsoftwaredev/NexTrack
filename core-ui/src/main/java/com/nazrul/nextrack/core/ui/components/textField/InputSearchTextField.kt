package com.nazrul.nextrack.core.ui.components.textField

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme

@Composable
fun InputSearchTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    brandColor: Color = NexTheme.colors.primary,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onClear: (() -> Unit)? = null
) {
    val colors = NexTheme.colors
    val radius = NexTheme.radius

    // Cache standard lambda parameters safely
    val currentOnClear by rememberUpdatedState(onClear)
    val currentOnValueChange by rememberUpdatedState(onValueChange)

    OutlinedTextField(
        value = value,
        onValueChange = currentOnValueChange,
        modifier = modifier.fillMaxWidth(),
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary
        ),
        placeholder = {
            Text(
                text = placeholder,
                color = colors.textMuted,
                style = MaterialTheme.typography.bodyLarge
            )
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(
                    onClick = {
                        currentOnValueChange("")
                        currentOnClear?.invoke()
                    },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search query",
                        tint = colors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        },
        singleLine = true,
        keyboardOptions = keyboardOptions,
        shape = RoundedCornerShape(radius.md),
        colors = OutlinedTextFieldDefaults.colors(
            // Text color mapping
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary,

            // Native state managed background fill
            focusedContainerColor = colors.surfaceVariant.copy(alpha = 0.3f),
            unfocusedContainerColor = colors.surface.copy(alpha = 0.55f),

            // Elegant premium border accents handling natively
            focusedBorderColor = brandColor.copy(alpha = 0.4f),
            unfocusedBorderColor = colors.border.copy(alpha = 0.1f),

            cursorColor = brandColor
        )
    )
}