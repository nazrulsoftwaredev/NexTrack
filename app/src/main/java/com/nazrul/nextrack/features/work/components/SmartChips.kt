package com.nazrul.nextrack.features.work.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme

data class SmartChipData(
    val label: String,
    val value: String,
    val color: Color,
    val filterAction: () -> Unit
)

@Composable
fun SmartChips(
    overdueCount: Int,
    todayCount: Int,
    unpaidTotal: Double,
    emergencyCount: Int,
    onOverdueClick: () -> Unit = {},
    onTodayClick: () -> Unit = {},
    onUnpaidClick: () -> Unit = {},
    onEmergencyClick: () -> Unit = {}
) {
    val colors = NexTheme.colors

    val chips = buildList {
        if (overdueCount > 0) add(SmartChipData("⚠ Overdue", "$overdueCount", colors.error, onOverdueClick))
        if (todayCount > 0) add(SmartChipData("📅 Today", "$todayCount", colors.primary, onTodayClick))
        if (unpaidTotal > 0) add(SmartChipData("💰 Unpaid", "৳${(unpaidTotal / 1000).toInt()}k", colors.warning, onUnpaidClick))
        if (emergencyCount > 0) add(SmartChipData("🔥 Urgent", "$emergencyCount", colors.error, onEmergencyClick))
    }

    if (chips.isEmpty()) return

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        items(chips.size) { i ->
            val chip = chips[i]
            Surface(
                onClick = chip.filterAction,
                shape = RoundedCornerShape(20.dp),
                color = chip.color.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, chip.color.copy(alpha = 0.3f))
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(chip.label, style = MaterialTheme.typography.labelSmall, color = chip.color)
                    Text(chip.value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = chip.color)
                }
            }
        }
    }
}
