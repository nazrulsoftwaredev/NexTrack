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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.*
import com.nazrul.nextrack.core.ui.components.SkeletonLoader
import com.nazrul.nextrack.core.ui.theme.Primary
import com.nazrul.nextrack.core.ui.theme.Success
import com.nazrul.nextrack.core.ui.theme.Warning
import com.nazrul.nextrack.features.common.AddDueModal
import com.nazrul.nextrack.features.common.RecordPaymentModal
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlin.math.absoluteValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DueScreen(
    onNavigateToDetails: (Long) -> Unit,
    viewModel: DueViewModel = hiltViewModel()
) {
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

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add Due") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 80.dp)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 1. Hero Summary Card (Dashboard Style)
            DueHeroCard(
                netBalance = netBalance,
                receivableTotal = receivableTotal,
                payableTotal = payableTotal,
                overdueCount = (receivables + payables).count { it.statusType == DueStatus.Overdue }
            )

            // 2. Search & Filter Row
            DueSearchFilterRow(
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                selectedFilter = filterStatus,
                onFilterSelected = { filterStatus = it }
            )

            // 3. Segmented Tabs
            DueSegmentedControl(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it },
                receivableCount = receivables.count { !it.isCompleted },
                payableCount = payables.count { !it.isCompleted }
            )

            if (isLoading) {
                Column(modifier = Modifier.padding(16.dp)) {
                    repeat(5) {
                        SkeletonLoader(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                                .padding(vertical = 8.dp),
                            shape = RoundedCornerShape(20.dp)
                        )
                    }
                }
            } else {
                val currentList = remember(selectedTab, receivables, payables, filterStatus, searchQuery, peopleMap) {
                    val baseList = if (selectedTab == 0) receivables else payables
                    baseList.filter { due ->
                        val personName = peopleMap[due.networkEntityId]?.name ?: ""
                        val matchesSearch = personName.contains(searchQuery, ignoreCase = true)
                        val matchesFilter = when (filterStatus) {
                            "Overdue" -> due.statusType == DueStatus.Overdue
                            "Partial" -> due.statusType == DueStatus.Partial
                            "Completed" -> due.statusType == DueStatus.Completed
                            "Upcoming" -> due.statusType == DueStatus.Upcoming
                            else -> true
                        }
                        matchesSearch && matchesFilter
                    }
                }
                
                if (currentList.isEmpty()) {
                    DueEmptyState(selectedTab, filterStatus) { showAddDialog = true }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 140.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(currentList, key = { it.id }) { due ->
                            DueCard(
                                due = due,
                                person = peopleMap[due.networkEntityId],
                                onClick = { onNavigateToDetails(due.id) },
                                onLongClick = { dueForQuickAction = due }
                            )
                        }
                    }
                }
            }
        }
    }

    // Modals
    if (showAddDialog) {
        AddDueModal(
            networkEntities = peopleList,
            onDismiss = { showAddDialog = false },
            onConfirm = { networkEntityId, amount, dueDate, type, notes ->
                val person = peopleList.find { it.id == networkEntityId }
                if (person != null) {
                    viewModel.addDue(person, amount, dueDate, type, notes)
                }
                showAddDialog = false
            }
        )
    }

    dueToPay?.let { due ->
        RecordPaymentModal(
            due = due,
            wallets = wallets,
            onDismiss = { dueToPay = null },
            onConfirm = { walletId, amount ->
                viewModel.recordPayment(due, amount, walletId)
                dueToPay = null
            }
        )
    }

    dueForQuickAction?.let { due ->
        ModalBottomSheet(
            onDismissRequest = { dueForQuickAction = null }
        ) {
            QuickDueActions(
                due = due,
                person = peopleMap[due.networkEntityId],
                onAction = { action ->
                    dueForQuickAction = null
                    when (action) {
                        "pay" -> dueToPay = due
                        "view" -> onNavigateToDetails(due.id)
                        "delete" -> viewModel.deleteDue(due)
                    }
                }
            )
        }
    }
}

@Composable
fun QuickDueActions(
    due: Due,
    person: NetworkEntity?,
    onAction: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = person?.name ?: "Due Action",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        ListItem(
            headlineContent = { Text("View Details") },
            leadingContent = { Icon(Icons.Default.Info, contentDescription = null) },
            modifier = Modifier.clickable { onAction("view") }
        )
        
        if (!due.isCompleted) {
            ListItem(
                headlineContent = { Text(if (due.type == DueType.Receivable) "Record Payment" else "Make Payment") },
                leadingContent = { Icon(Icons.Default.Payments, contentDescription = null) },
                modifier = Modifier.clickable { onAction("pay") }
            )
        }

        ListItem(
            headlineContent = { Text("Delete", color = MaterialTheme.colorScheme.error) },
            leadingContent = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            modifier = Modifier.clickable { onAction("delete") }
        )
        
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun DueHeroCard(
    netBalance: Double,
    receivableTotal: Double,
    payableTotal: Double,
    overdueCount: Int
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(28.dp),
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            val label = if (netBalance >= 0) "People owe you" else "You owe"
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = netBalance.absoluteValue.formatToBDT(),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Black,
                color = if (netBalance >= 0) Success else MaterialTheme.colorScheme.error
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Column {
                    Text(
                        text = "Receivable",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = receivableTotal.formatToBDT(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Success
                    )
                }
                Column {
                    Text(
                        text = "Payable",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = payableTotal.formatToBDT(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Warning
                    )
                }
            }

            if (overdueCount > 0) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    Text(
                        text = "$overdueCount overdue dues need attention",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DueSearchFilterRow(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedFilter: String,
    onFilterSelected: (String) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            placeholder = { Text("Search by name...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                focusedBorderColor = MaterialTheme.colorScheme.primary
            ),
            singleLine = true
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            val filters = listOf("All", "Upcoming", "Overdue", "Partial", "Completed")
            items(filters) { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { onFilterSelected(filter) },
                    label = { Text(filter) },
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DueCard(
    due: Due,
    person: NetworkEntity?,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val accentColor = if (due.type == DueType.Receivable) Success else Warning
    val relativeDate = remember<String>(due.dueDate) { due.dueDate.getRelativeDate() }
    
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        color = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
        shape = RoundedCornerShape(20.dp),
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            // Priority Accent Strip
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(if (due.statusType == DueStatus.Overdue) MaterialTheme.colorScheme.error else accentColor)
            )

            Column(modifier = Modifier.padding(16.dp).weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Avatar
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = person?.name?.take(1)?.uppercase() ?: "?",
                            style = MaterialTheme.typography.titleSmall,
                            color = accentColor,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = person?.name ?: "Unknown",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = relativeDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (due.statusType == DueStatus.Overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = due.remainingAmount.formatToBDT(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = if (due.isCompleted) Success else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (!due.isCompleted) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { due.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = accentColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
                
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(due.statusType)
                    if (due.paymentHistory.isNotEmpty()) {
                        Text(
                            text = "• ${due.paymentHistory.size} payments",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatusPill(status: DueStatus) {
    val color = when(status) {
        DueStatus.Completed -> Success
        DueStatus.Overdue -> MaterialTheme.colorScheme.error
        DueStatus.DueToday -> Warning
        DueStatus.Partial -> Primary
        DueStatus.Upcoming -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    
    Surface(
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = status.name.uppercase(),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            fontSize = 8.sp
        )
    }
}

@Composable
fun DueSegmentedControl(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    receivableCount: Int,
    payableCount: Int
) {
    Surface(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
            .height(48.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        shape = RoundedCornerShape(24.dp)
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            TabPill(
                label = "Receivables",
                count = receivableCount,
                isSelected = selectedTab == 0,
                onClick = { onTabSelected(0) },
                modifier = Modifier.weight(1f)
            )
            TabPill(
                label = "Payables",
                count = payableCount,
                isSelected = selectedTab == 1,
                onClick = { onTabSelected(1) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun TabPill(
    label: String,
    count: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor by animateColorAsState(
        if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        label = "tabBackground"
    )
    val contentColor by animateColorAsState(
        if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "tabContent"
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(24.dp))
            .background(backgroundColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor
            )
            if (count > 0) {
                Surface(
                    color = (if (isSelected) Color.White else MaterialTheme.colorScheme.primary).copy(alpha = 0.2f),
                    shape = CircleShape
                ) {
                    Text(
                        text = count.toString(),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                }
            }
        }
    }
}

@Composable
fun DueEmptyState(tab: Int, filter: String, onAddClick: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (tab == 0) Icons.Default.Celebration else Icons.Default.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
            )
            Text(
                text = if (filter == "All") {
                    if (tab == 0) "You're all clear! 🎉\nNo pending receivables." 
                    else "All settled! 💸\nNo pending payables."
                } else {
                    "No $filter dues found."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Button(
                onClick = onAddClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    contentColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Your First Due", fontWeight = FontWeight.Bold)
            }
        }
    }
}
