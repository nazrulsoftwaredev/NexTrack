package com.nazrul.nextrack.features.work.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.components.AppBottomSheet
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.work.data.WorkFilter
import com.nazrul.nextrack.features.work.data.WorkSortType

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkFilterSheet(
    currentFilter: WorkFilter,
    onApply: (WorkFilter) -> Unit,
    onDismiss: () -> Unit
) {
    var filter by remember { mutableStateOf(currentFilter) }

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text("Filters", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = Neutral100)

            // Status
            FilterSection("Status") {
                val statuses = listOf("Pending", "Confirmed", "In Progress", "Completed", "Cancelled")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    statuses.forEach { status ->
                        val selected = filter.status == status
                        FilterChip(selected = selected, onClick = { filter = filter.copy(status = if (selected) null else status) }, label = { Text(status) }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Primary500, selectedLabelColor = Color.White, containerColor = Neutral750, labelColor = Neutral300), border = null)
                    }
                }
            }

            // Sort
            FilterSection("Sort By") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WorkSortType.entries.forEach { sort ->
                        val label = when (sort) { WorkSortType.DATE_DESC -> "Newest"; WorkSortType.DATE_ASC -> "Oldest"; WorkSortType.INCOME_DESC -> "Highest Revenue"; WorkSortType.INCOME_ASC -> "Lowest Revenue" }
                        val selected = filter.sortBy == sort
                        FilterChip(selected = selected, onClick = { filter = filter.copy(sortBy = sort) }, label = { Text(label) }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Primary500, selectedLabelColor = Color.White, containerColor = Neutral750, labelColor = Neutral300), border = null)
                    }
                }
            }

            // Date presets
            FilterSection("Date Range") {
                val now = System.currentTimeMillis()
                val presets = listOf(
                    "Today" to (now - 86400000L),
                    "This Week" to (now - 7 * 86400000L),
                    "This Month" to (now - 30 * 86400000L),
                    "Last 90 Days" to (now - 90 * 86400000L),
                    "This Year" to (now - 365 * 86400000L),
                    "All Time" to null
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { (label, fromDate) ->
                        val selected = filter.fromDate == fromDate
                        FilterChip(selected = selected, onClick = { filter = filter.copy(fromDate = fromDate, toDate = if (fromDate != null) now else null) }, label = { Text(label) }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Primary500, selectedLabelColor = Color.White, containerColor = Neutral750, labelColor = Neutral300), border = null)
                    }
                }
            }

            // Actions
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { filter = WorkFilter(); onApply(WorkFilter()); onDismiss() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                    Text("Clear All")
                }
                Button(onClick = { onApply(filter); onDismiss() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Primary500)) {
                    Text("Apply", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun FilterSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = Neutral400, fontWeight = FontWeight.SemiBold)
        content()
    }
}
