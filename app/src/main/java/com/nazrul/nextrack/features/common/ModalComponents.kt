package com.nazrul.nextrack.features.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.nazrul.nextrack.core.domain.model.Item
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.theme.NexTheme
import androidx.compose.foundation.BorderStroke

data class DueItemSelection(
    val item: Item,
    val quantity: Double
)

@Composable
internal fun DetailItem(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = NexTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
internal fun QuickAmountButton(
    label: String, onClick: () -> Unit, modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(8.dp),
        color = colors.surfaceVariant.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
internal fun SuggestionContainer(content: @Composable () -> Unit) {
    val colors = NexTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .zIndex(10f),
        shape = RoundedCornerShape(16.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.borderSubtle),
        tonalElevation = 8.dp,
    ) {
        Box(modifier = Modifier.heightIn(max = 200.dp)) {
            content()
        }
    }
}

@Composable
internal fun SuggestionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    val colors = NexTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
        }
        Icon(
            Icons.Default.NorthWest,
            null,
            tint = colors.textMuted,
            modifier = Modifier.size(16.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CreateItemDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, price: Double, category: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    val canSave = name.isNotBlank() && price.toDoubleOrNull() != null
    val colors = NexTheme.colors

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = {
            Text("Create New Item", color = colors.textPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Item name",
                    placeholder = "Rice, Oil, Cigarettes...",
                    modifier = Modifier.fillMaxWidth()
                )
                AppTextField(
                    value = price,
                    onValueChange = {
                        if (it.isEmpty() || it.all { ch -> ch.isDigit() || ch == '.' }) price = it
                    },
                    label = "Unit price (৳)",
                    placeholder = "0.00",
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                AppTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = "Category (optional)",
                    placeholder = "Groceries, Bills...",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { price.toDoubleOrNull()?.let { onSave(name.trim(), it, category.trim()) } },
                enabled = canSave
            ) { Text("Save", color = colors.primary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
        }
    )
}
