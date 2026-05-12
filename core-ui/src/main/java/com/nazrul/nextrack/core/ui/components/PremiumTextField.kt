package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme

@Composable
fun PremiumTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    singleLine: Boolean = true,
    brandColor: Color = NexTheme.colors.primary
) {
    var isFocused by remember { mutableStateOf(false) }
    val colors = NexTheme.colors

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, fontWeight = FontWeight.Medium)

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (isFocused) colors.surfaceVariant.copy(alpha = 0.2f) else colors.surface.copy(alpha = 0.4f),
            border = BorderStroke(
                width = 1.dp,
                color = if (isFocused) brandColor.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.03f)
            ),
            modifier = Modifier.fillMaxWidth().height(58.dp)
        ) {
            TextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = { Text(placeholder, color = colors.textMuted, style = MaterialTheme.typography.bodyMedium) },
                leadingIcon = leadingIcon,
                modifier = Modifier.fillMaxWidth().onFocusChanged { isFocused = it.isFocused },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = brandColor,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                keyboardOptions = keyboardOptions,
                singleLine = singleLine,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
            )
        }
    }
}

