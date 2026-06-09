package com.nazrul.nextrack.core.ui.components.textField

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.MenuAnchorType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchSuggestionTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    showSuggestions: Boolean,
    onSuggestionsDismiss: () -> Unit,
    suggestions: @Composable () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val spacing = NexTheme.spacing

    ExposedDropdownMenuBox(
        expanded = isFocused && showSuggestions,
        onExpandedChange = { if (!it) onSuggestionsDismiss() },
        modifier = modifier
    ) {
        InputSearchTextField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            placeholder = placeholder,
            leadingIcon = leadingIcon,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryEditable)
                .onFocusChanged { isFocused = it.isFocused }
        )

        if (showSuggestions) {
            val colors = NexTheme.colors
            val radius = NexTheme.radius
            ExposedDropdownMenu(
                expanded = isFocused && showSuggestions,
                onDismissRequest = onSuggestionsDismiss,
                modifier = Modifier
                    .heightIn(max = 280.dp)
                    .background(colors.surfaceSecondary)
                    .border(1.dp, colors.border, RoundedCornerShape(radius.md))
            ) {
                Column(modifier = Modifier.padding(vertical = spacing.xs)) {
                    suggestions()
                }
            }
        }
    }
}
