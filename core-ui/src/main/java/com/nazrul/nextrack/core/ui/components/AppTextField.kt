package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.Neutral400
import com.nazrul.nextrack.core.ui.theme.Neutral600
import com.nazrul.nextrack.core.ui.theme.Primary400
import com.nazrul.nextrack.core.ui.theme.Primary500

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    enabled: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(text = label, style = MaterialTheme.typography.bodySmall) },
        placeholder = placeholder?.let { { Text(text = it, color = Neutral400) } },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        isError = isError,
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        enabled = enabled,
        shape = RoundedCornerShape(NexTheme.radius.sm),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Primary500,
            unfocusedBorderColor = Neutral600,
            cursorColor = Primary400,
            focusedLabelColor = Primary400,
            unfocusedLabelColor = Neutral400
        )
    )
}
