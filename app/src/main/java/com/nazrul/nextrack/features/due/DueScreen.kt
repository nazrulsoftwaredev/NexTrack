package com.nazrul.nextrack.features.due

import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.*
import com.nazrul.nextrack.core.ui.components.SkeletonLoader
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.common.AddDueModal
import com.nazrul.nextrack.features.common.RecordPaymentModal
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlin.math.absoluteValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DueScreen(onNavigateToDetails: (Long) -> Unit, viewModel: DueViewModel = hiltViewModel()) {
    val payables by viewModel.payables.collectAsState()
    val receivables by viewModel.receivables.collectAsState()
    val peopleMap by viewModel.peopleMap.collectAsState()
    val peopleList by viewModel.peopleList.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var filterStatus by remember { mutableStateOf("All") }
    var showAddDialog by remember { mutableStateOf(false) }
    var dueForQuickAction by remember { mutableStateOf<Due?>(null) }
    var dueToPay by remember { mutableStateOf<Due?>(null) }

    val receivableTotal = remember(receivables) { receivables.sumOf { it.remainingAmount } }
    val payableTotal = remember(payables) { payables.sumOf { it.remainingAmount } }
    val netBalance = receivableTotal - payableTotal

    Column(modifier = Modifier.fillMaxSize()) {
        DueHeroCard(netBalance, receivableTotal, payableTotal, (receivables + payables).count { it.statusType == DueStatus.Overdue })
        DueSearchFilterRow(searchQuery, { searchQuery = it }, filterStatus, { filterStatus = it })
        DueSegmentedControl(selectedTab, { selectedTab = it }, receivables.count { !it.isCompleted }, payables.count { !it.isCompleted })

        if (isLoading) {
            Column(Modifier.padding(20.dp)) { repeat(4) { SkeletonLoader(Modifier.fillMaxWidth().height(80.dp).padding(vertical = 6.dp), RoundedCornerShape(NexTheme.radius.md)) } }
        } else {
            val currentList = remember(selectedTab, receivables, payables, filterStatus, searchQuery, peopleMap) {
                val base = if (selectedTab == 0) receivables else payables
                base.filter { due ->
                    val name = peopleMap[due.networkEntityId]?.name ?: ""
                    val matchSearch = name.contains(searchQuery, true)
                    val matchFilter = when (filterStatus) { "Overdue" -> due.statusType == DueStatus.Overdue; "Partial" -> due.statusType == DueStatus.Partial; "Completed" -> due.statusType == DueStatus.Completed; "Upcoming" -> due.statusType == DueStatus.Upcoming; else -> true }
                    matchSearch && matchFilter
                }
            }
            if (currentList.isEmpty()) DueEmptyState(selectedTab, filterStatus) { showAddDialog = true }
            else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 8.dp, 20.dp, 140.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(currentList, key = { it.id }) { due -> DueCard(due, peopleMap[due.networkEntityId], { onNavigateToDetails(due.id) }, { dueForQuickAction = due }) }
            }
        }
    }

    if (showAddDialog) AddDueModal(peopleList, { showAddDialog = false }) { id, amt, date, type, notes -> peopleList.find { it.id == id }?.let { viewModel.addDue(it, amt, date, type, notes) }; showAddDialog = false }
    dueToPay?.let { due -> RecordPaymentModal(due, wallets, { dueToPay = null }) { wId, amt -> viewModel.recordPayment(due, amt, wId); dueToPay = null } }
    dueForQuickAction?.let { due ->
        ModalBottomSheet(onDismissRequest = { dueForQuickAction = null }, containerColor = Neutral850) {
            QuickDueActions(due, peopleMap[due.networkEntityId]) { action -> dueForQuickAction = null; when (action) { "pay" -> dueToPay = due; "view" -> onNavigateToDetails(due.id); "delete" -> viewModel.deleteDue(due) } }
        }
    }
}

@Composable
fun QuickDueActions(due: Due, person: NetworkEntity?, onAction: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(24.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(person?.name ?: "Due Action", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Neutral100)
        HorizontalDivider(color = Neutral700)
        ListItem(headlineContent = { Text("View Details", color = Neutral200) }, leadingContent = { Icon(Icons.Default.Info, null, tint = Primary400) }, modifier = Modifier.clickable { onAction("view") })
        if (!due.isCompleted) ListItem(headlineContent = { Text(if (due.type == DueType.Receivable) "Record Payment" else "Make Payment", color = Neutral200) }, leadingContent = { Icon(Icons.Default.Payments, null, tint = Success400) }, modifier = Modifier.clickable { onAction("pay") })
        ListItem(headlineContent = { Text("Delete", color = Error400) }, leadingContent = { Icon(Icons.Default.Delete, null, tint = Error400) }, modifier = Modifier.clickable { onAction("delete") })
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun DueHeroCard(netBalance: Double, receivableTotal: Double, payableTotal: Double, overdueCount: Int) {
    Surface(Modifier.fillMaxWidth().padding(20.dp), color = Neutral850, shape = RoundedCornerShape(NexTheme.radius.xl)) {
        Column(Modifier.padding(20.dp)) {
            Text(if (netBalance >= 0) "People owe you" else "You owe", style = MaterialTheme.typography.labelLarge, color = Neutral500)
            Text(netBalance.absoluteValue.formatToBDT(), style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, color = if (netBalance >= 0) Success400 else Error400)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column { Text("Receivable", style = MaterialTheme.typography.labelSmall, color = Neutral500); Text(receivableTotal.formatToBDT(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Success400) }
                Column { Text("Payable", style = MaterialTheme.typography.labelSmall, color = Neutral500); Text(payableTotal.formatToBDT(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Warning400) }
            }
            if (overdueCount > 0) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.ErrorOutline, null, tint = Error400, modifier = Modifier.size(14.dp))
                    Text("$overdueCount overdue", style = MaterialTheme.typography.bodySmall, color = Error400, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
fun DueSearchFilterRow(searchQuery: String, onSearchChange: (String) -> Unit, selectedFilter: String, onFilterSelected: (String) -> Unit) {
    Column(Modifier.padding(horizontal = 20.dp)) {
        OutlinedTextField(
            value = searchQuery, onValueChange = onSearchChange, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            placeholder = { Text("Search by name...", color = Neutral500) }, leadingIcon = { Icon(Icons.Default.Search, null, tint = Neutral500) },
            shape = RoundedCornerShape(NexTheme.radius.sm), singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Neutral700, focusedBorderColor = Primary500, cursorColor = Primary400)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 10.dp)) {
            items(listOf("All", "Upcoming", "Overdue", "Partial", "Completed")) { filter ->
                FilterChip(selected = selectedFilter == filter, onClick = { onFilterSelected(filter) }, label = { Text(filter) }, shape = RoundedCornerShape(NexTheme.radius.sm),
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Primary500.copy(alpha = 0.15f), selectedLabelColor = Primary400))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DueCard(due: Due, person: NetworkEntity?, onClick: () -> Unit, onLongClick: () -> Unit) {
    val accentColor = if (due.type == DueType.Receivable) Success400 else Warning400
    val relativeDate = remember(due.dueDate) { due.dueDate.getRelativeDate() }
    Surface(Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick), color = Neutral850, shape = RoundedCornerShape(NexTheme.radius.md)) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(3.dp).fillMaxHeight().background(if (due.statusType == DueStatus.Overdue) Error400 else accentColor))
            Column(Modifier.padding(14.dp).weight(1f)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(accentColor.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                        Text(person?.name?.take(1)?.uppercase() ?: "?", style = MaterialTheme.typography.titleSmall, color = accentColor, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(person?.name ?: "Unknown", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = Neutral100)
                        Text(relativeDate, style = MaterialTheme.typography.labelSmall, color = if (due.statusType == DueStatus.Overdue) Error400 else Neutral500)
                    }
                    Text(due.remainingAmount.formatToBDT(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (due.isCompleted) Success400 else Neutral100)
                }
                if (!due.isCompleted) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(progress = { due.progress }, Modifier.fillMaxWidth().height(4.dp).clip(CircleShape), color = accentColor, trackColor = Neutral750)
                }
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(due.statusType)
                    if (due.paymentHistory.isNotEmpty()) Text("• ${due.paymentHistory.size} payments", style = MaterialTheme.typography.labelSmall, color = Neutral500)
                }
            }
        }
    }
}

@Composable
fun StatusPill(status: DueStatus) {
    val color = when (status) { DueStatus.Completed -> Success400; DueStatus.Overdue -> Error400; DueStatus.DueToday -> Warning400; DueStatus.Partial -> Primary400; DueStatus.Upcoming -> Neutral400 }
    Surface(color = color.copy(alpha = 0.1f), shape = RoundedCornerShape(4.dp)) {
        Text(status.name.uppercase(), Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = color, fontSize = 9.sp)
    }
}

@Composable
fun DueSegmentedControl(selectedTab: Int, onTabSelected: (Int) -> Unit, receivableCount: Int, payableCount: Int) {
    Surface(Modifier.padding(horizontal = 20.dp, vertical = 8.dp).fillMaxWidth().height(44.dp), color = Neutral800, shape = RoundedCornerShape(NexTheme.radius.sm)) {
        Row(Modifier.fillMaxSize()) {
            TabPill("Receivables", receivableCount, selectedTab == 0, { onTabSelected(0) }, Modifier.weight(1f))
            TabPill("Payables", payableCount, selectedTab == 1, { onTabSelected(1) }, Modifier.weight(1f))
        }
    }
}

@Composable
fun TabPill(label: String, count: Int, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val bg by animateColorAsState(if (isSelected) Primary500 else Color.Transparent, label = "tab_bg")
    val fg by animateColorAsState(if (isSelected) Color.White else Neutral400, label = "tab_fg")
    Box(modifier.fillMaxHeight().clip(RoundedCornerShape(NexTheme.radius.sm)).background(bg).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium, color = fg)
            if (count > 0) Surface(color = (if (isSelected) Color.White else Primary500).copy(alpha = 0.2f), shape = CircleShape) {
                Text(count.toString(), Modifier.padding(horizontal = 5.dp, vertical = 1.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = fg)
            }
        }
    }
}

@Composable
fun DueEmptyState(tab: Int, filter: String, onAddClick: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(if (tab == 0) Icons.Default.Celebration else Icons.Default.CheckCircle, null, Modifier.size(56.dp), tint = Primary500.copy(alpha = 0.3f))
            Text(if (filter == "All") { if (tab == 0) "No pending receivables" else "No pending payables" } else "No $filter dues", style = MaterialTheme.typography.bodyLarge, color = Neutral400, textAlign = TextAlign.Center)
            Button(onClick = onAddClick, shape = RoundedCornerShape(NexTheme.radius.sm), colors = ButtonDefaults.buttonColors(containerColor = Primary500.copy(alpha = 0.1f), contentColor = Primary400)) {
                Icon(Icons.Default.Add, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text("Add Due", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
