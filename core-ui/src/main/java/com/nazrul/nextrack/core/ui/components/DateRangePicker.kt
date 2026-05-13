package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun DateFilterChip(
    label: String,
    date: Long?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Neutral850,
        border = BorderStroke(1.dp, if (date != null) Primary400.copy(alpha = 0.5f) else Neutral800)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Default.CalendarToday, 
                null, 
                tint = if (date != null) Primary400 else Neutral500,
                modifier = Modifier.size(16.dp)
            )
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = Neutral500)
                Text(
                    date?.let { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(it)) } ?: "Select",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = if (date != null) Neutral100 else Neutral600
                )
            }
        }
    }
}

@Composable
fun DateRangePickerRow(
    startDate: Long?,
    endDate: Long?,
    onStartDateClick: () -> Unit,
    onEndDateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DateFilterChip(
            label = "From",
            date = startDate,
            onClick = onStartDateClick,
            modifier = Modifier.weight(1f)
        )
        DateFilterChip(
            label = "To",
            date = endDate,
            onClick = onEndDateClick,
            modifier = Modifier.weight(1f)
        )
    }
}
