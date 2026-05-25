package com.nazrul.nextrack.features.due

import androidx.activity.ComponentActivity
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.*
import com.nazrul.nextrack.core.ui.components.AppBottomSheet
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppSearchBar
import com.nazrul.nextrack.core.ui.components.SkeletonLoader
import com.nazrul.nextrack.core.ui.components.StaggeredEntrance
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.common.AddReceivableModal
import com.nazrul.nextrack.features.common.AddPayableModal
import com.nazrul.nextrack.features.common.RecordPaymentModal
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.ui.components.textField.AppTextField

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DueScreen(
    onNavigateToDetails: (Long) -> Unit,
    onNavigateToPersonDues: (Long, String) -> Unit = { _, _ -> },
    viewModel: DueViewModel = hiltViewModel(viewModelStoreOwner = LocalContext.current as ComponentActivity),
    initiallyShowAddDialog: Boolean = false
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val payableGroups by viewModel.payableGroups.collectAsStateWithLifecycle()
    val receivableGroups by viewModel.receivableGroups.collectAsStateWithLifecycle()
    val peopleMap by viewModel.peopleMap.collectAsStateWithLifecycle()
    val peopleList by viewModel.peopleList.collectAsStateWithLifecycle()
    val wallets by viewModel.wallets.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val filterStatus by viewModel.filterStatus.collectAsStateWithLifecycle()
    val currentSearch by viewModel.searchQuery.collectAsStateWithLifecycle()
    val startDate by viewModel.startDate.collectAsStateWithLifecycle()
    val endDate by viewModel.endDate.collectAsStateWithLifecycle()
    val receivableTotal by viewModel.receivableTotal.collectAsStateWithLifecycle()
    val payableTotal by viewModel.payableTotal.collectAsStateWithLifecycle()
    val overdueCount by viewModel.overdueCount.collectAsStateWithLifecycle()
    val activeReceivableCount by viewModel.activeReceivableCount.collectAsStateWithLifecycle()
    val activePayableCount by viewModel.activePayableCount.collectAsStateWithLifecycle()
    val activeProjects by viewModel.activeProjects.collectAsStateWithLifecycle()
    
    val pagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()

    var localSearchQuery by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(localSearchQuery) { viewModel.setSearchQuery(localSearchQuery) }
    
    var showAddDialog by remember { mutableStateOf(initiallyShowAddDialog) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var dueForQuickAction by remember { mutableStateOf<Due?>(null) }
    var dueToPay by remember { mutableStateOf<Due?>(null) }
    var dueToEdit by remember { mutableStateOf<Due?>(null) }
    var dueToDelete by remember { mutableStateOf<Due?>(null) }

    val netBalance = receivableTotal - payableTotal

    // Staggered entrance animation state
    var showContent by rememberSaveable { mutableStateOf(false) }
    
    LaunchedEffect(viewModel) {
        viewModel.triggerAddModal.collect {
            showAddDialog = true
        }
    }

    LaunchedEffect(Unit) {
        viewModel.navigateToDue.collect { dueId ->
            onNavigateToDetails(dueId)
        }
    }

    LaunchedEffect(isLoading) {
        if (!isLoading && !showContent) {
            delay(50)
            showContent = true
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            StaggeredEntrance(visible = showContent, index = 0) {
                DueHeroCard(netBalance, receivableTotal, payableTotal, overdueCount)
            }

            StaggeredEntrance(visible = showContent, index = 1) {
                AppSearchBar(
                    query = localSearchQuery,
                    onQueryChange = { localSearchQuery = it },
                    placeholder = "Search dues...",
                    modifier = Modifier.padding(horizontal = spacing.xxl, vertical = spacing.sm)
                )
            }
            
            StaggeredEntrance(visible = showContent, index = 2) {
                DueSegmentedControl(
                    pagerState = pagerState,
                    receivableCount = activeReceivableCount,
                    payableCount = activePayableCount
                )
            }

            // Filter button + pills
            Row(
                Modifier.fillMaxWidth().padding(horizontal = spacing.lg, vertical = spacing.xs),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val pills = buildList {
                    filterStatus?.let { add(com.nazrul.nextrack.core.ui.components.FilterPill("Status: $it") { viewModel.setFilterStatus(null) }) }
                    if (currentSearch.isNotBlank()) add(com.nazrul.nextrack.core.ui.components.FilterPill("\"$currentSearch\"") { localSearchQuery = ""; viewModel.setSearchQuery("") })
                    if (startDate != null || endDate != null) add(com.nazrul.nextrack.core.ui.components.FilterPill("Date filtered") { viewModel.setDateRange(null, null) })
                }

                if (pills.isNotEmpty()) {
                    com.nazrul.nextrack.core.ui.components.AppFilterPills(
                        pills = pills,
                        onClearAll = { viewModel.clearFilters(); localSearchQuery = "" },
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(spacing.sm))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showAddDialog = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Add, null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                    }
                    com.nazrul.nextrack.core.ui.components.AppFilterButton(
                        onClick = { showFilterSheet = true },
                        isActive = filterStatus != null || currentSearch.isNotBlank() || startDate != null
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.Top,
                beyondViewportPageCount = 1
            ) { page ->
                if (isLoading) {
                    Column(Modifier.padding(20.dp)) { repeat(4) { SkeletonLoader(Modifier.fillMaxWidth().height(80.dp).padding(vertical = spacing.sm), RoundedCornerShape(radius.md)) } }
                } else {
                    val groups = if (page == 0) receivableGroups else payableGroups
                    
                    if (groups.isEmpty()) DueEmptyState(page, filterStatus ?: "All") { showAddDialog = true }
                    else StaggeredEntrance(visible = showContent, index = 2) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(), 
                            contentPadding = PaddingValues(horizontal = spacing.xxl, vertical = spacing.sm), 
                            verticalArrangement = Arrangement.spacedBy(spacing.chipGap)
                        ) {
                            item(key = "header") {
                                Text(
                                    text = if (page == 0) "Expected Income" else "Outstanding Bills",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = spacing.sm)
                                )
                            }
                            items(groups, key = { it.personId }) { group ->
                                val person = peopleMap[group.personId]
                                if (group.dueCount == 1) {
                                    val due = group.dues.first()
                                    DueCard(
                                        due = due,
                                        person = person,
                                        onClick = { onNavigateToDetails(due.id) },
                                        onLongClick = { dueForQuickAction = due }
                                    )
                                } else {
                                    GroupedDueCard(
                                        group = group,
                                        person = person,
                                        dueType = if (page == 0) DueType.Receivable else DueType.Payable,
                                        onClick = { onNavigateToPersonDues(group.personId, if (page == 0) "Receivable" else "Payable") }
                                    )
                                }
                            }
                            item(key = "spacer") { Spacer(Modifier.height(140.dp)) }
                        }
                    }
                }
            }
        }

        // FAB
        Box(modifier = Modifier.align(Alignment.BottomEnd).padding(end = spacing.lg, bottom = 96.dp)) {
            com.nazrul.nextrack.core.ui.components.AppFAB(
                onClick = { showAddDialog = true },
                icon = Icons.Default.Add,
                label = "Add Due"
            )
        }
    }

    if (showFilterSheet) {
        DueFilterSheet(
            currentStatus = filterStatus,
            currentSearch = currentSearch,
            currentStartDate = startDate,
            currentEndDate = endDate,
            onApply = { status, search, start, end -> localSearchQuery = search; viewModel.applyFilter(status, search, start, end) },
            onDismiss = { showFilterSheet = false }
        )
    }

    if (showAddDialog) {
        if (pagerState.currentPage == 0) {
            AddReceivableModal(peopleList, { showAddDialog = false }, activeProjects) { id, amt, date, notes, workLogId ->
                peopleList.find { it.id == id }?.let { viewModel.addDue(it, amt, date, DueType.Receivable, notes, workLogId = workLogId) }
                showAddDialog = false
            }
        } else {
            AddPayableModal(peopleList, { showAddDialog = false }) { id, amt, date, notes, subType ->
                peopleList.find { it.id == id }?.let { viewModel.addDue(it, amt, date, DueType.Payable, notes, subType) }
                showAddDialog = false
            }
        }
    }

    dueToPay?.let { due -> RecordPaymentModal(due, wallets, { dueToPay = null }) { wId, amt -> viewModel.recordPayment(due, amt, wId); dueToPay = null } }
    dueForQuickAction?.let { due ->
        AppBottomSheet(onDismissRequest = { dueForQuickAction = null }) {
            QuickDueActions(due, peopleMap[due.networkEntityId]) { action -> dueForQuickAction = null; when (action) { "pay" -> dueToPay = due; "view" -> onNavigateToDetails(due.id); "edit" -> dueToEdit = due; "delete" -> dueToDelete = due } }
        }
    }
    dueToEdit?.let { due ->
        EditDueModal(due = due, onDismiss = { dueToEdit = null }) { updated ->
            viewModel.updateDue(updated); dueToEdit = null
        }
    }
    dueToDelete?.let { due ->
        com.nazrul.nextrack.core.ui.components.DeleteConfirmDialog(
            title = "Delete Due?",
            message = "This will permanently delete this due and all its payment history.",
            onConfirm = { viewModel.deleteDue(due); dueToDelete = null },
            onDismiss = { dueToDelete = null }
        )
    }
}

@Composable
fun QuickDueActions(due: Due, person: NetworkEntity?, onAction: (String) -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    Column(Modifier.fillMaxWidth().padding(spacing.xxl).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        Text(person?.name ?: "Due Action", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colors.textPrimary)
        HorizontalDivider(color = colors.border)
        ListItem(headlineContent = { Text("View Details", color = colors.textPrimary) }, leadingContent = { Icon(Icons.Default.Info, null, tint = colors.primary) }, modifier = Modifier.clickable { onAction("view") })
        if (!due.isCompleted) {
            ListItem(headlineContent = { Text(if (due.type == DueType.Receivable) "Record Payment" else "Make Payment", color = colors.textPrimary) }, leadingContent = { Icon(Icons.Default.Payments, null, tint = colors.success) }, modifier = Modifier.clickable { onAction("pay") })
            ListItem(headlineContent = { Text("Edit Due", color = colors.textPrimary) }, leadingContent = { Icon(Icons.Default.Edit, null, tint = colors.accent) }, modifier = Modifier.clickable { onAction("edit") })
        }
        ListItem(headlineContent = { Text("Delete", color = colors.error) }, leadingContent = { Icon(Icons.Default.Delete, null, tint = colors.error) }, modifier = Modifier.clickable { onAction("delete") })
        Spacer(Modifier.height(spacing.lg))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditDueModal(due: Due, onDismiss: () -> Unit, onSave: (Due) -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    var amount by remember { mutableStateOf(due.totalAmount.toLong().toString()) }
    var notes by remember { mutableStateOf(due.notes) }

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().padding(spacing.xxl).navigationBarsPadding().imePadding(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text("Edit Due", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)

            AppTextField(
                value = amount,
                onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) amount = it },
                label = "Total Amount (৳)",
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            AppTextField(
                value = notes, onValueChange = { notes = it },
                label = "Notes", modifier = Modifier.fillMaxWidth()
            )

            Text("Paid: ${due.paidAmount.formatToBDT()} / ${due.totalAmount.formatToBDT()}", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)

            Spacer(Modifier.height(spacing.xs))
            AppButton(
                text = "Save Changes",
                onClick = {
                    val newAmount = amount.toDoubleOrNull() ?: due.totalAmount
                    onSave(due.copy(totalAmount = newAmount.coerceAtLeast(due.paidAmount), notes = notes))
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = (amount.toDoubleOrNull() ?: 0.0) > 0
            )
            Spacer(Modifier.height(spacing.xxl))
        }
    }
}

@Composable
fun DueHeroCard(netBalance: Double, receivableTotal: Double, payableTotal: Double, overdueCount: Int) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.xxl)
            .padding(top = spacing.screenPadding, bottom = spacing.md), 
        shape = RoundedCornerShape(radius.xl),
        color = colors.background.copy(alpha = 0.42f),
    ) {
        Column(Modifier.padding(spacing.xxl)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(
                        text = if (netBalance >= 0) "People owe you" else "You owe",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    Text(
                        text = netBalance.absoluteValue.formatToBDT(),
                        style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = (-0.5).sp),
                        color = if (netBalance >= 0) colors.success else colors.error,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (overdueCount > 0) {
                    Surface(color = colors.error.copy(alpha = 0.1f), shape = RoundedCornerShape(radius.sm)) {
                        Row(Modifier.padding(horizontal = spacing.sm, vertical = spacing.xs), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                            Icon(Icons.Default.ErrorOutline, null, tint = colors.error, modifier = Modifier.size(12.dp))
                            Text("$overdueCount", style = MaterialTheme.typography.labelSmall, color = colors.error, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(spacing.md))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(colors.success))
                    Text("Receivable", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Text(receivableTotal.formatToBDT(), style = MaterialTheme.typography.labelLarge, color = colors.success, fontWeight = FontWeight.SemiBold)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(colors.warning))
                    Text("Payable", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Text(payableTotal.formatToBDT(), style = MaterialTheme.typography.labelLarge, color = colors.warning, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DueCard(due: Due, person: NetworkEntity?, onClick: () -> Unit, onLongClick: () -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius
    val accentColor = if (due.type == DueType.Receivable) colors.success else colors.warning
    val relativeDate = remember(due.dueDate) { due.dueDate.getRelativeDate() }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick), 
        shape = RoundedCornerShape(radius.xl),
        color = colors.surface,
    ) {
        Row(
            modifier = Modifier.padding(spacing.itemGap),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            // Avatar with Status
            Box {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = person?.name?.take(1)?.uppercase() ?: "?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                }

                // Status dot
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(colors.background)
                        .align(Alignment.BottomEnd)
                        .padding(1.5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(if (due.statusType == DueStatus.Overdue) colors.error else accentColor)
                    )
                }
            }

            // Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = person?.name ?: "Unknown",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                    maxLines = 1
                )
                
                Text(
                    text = relativeDate,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (due.statusType == DueStatus.Overdue) colors.error.copy(alpha = 0.8f) else colors.textMuted
                )

                if (!due.isCompleted) {
                    Spacer(Modifier.height(spacing.sm))
                    LinearProgressIndicator(
                        progress = { due.progress }, 
                        modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape), 
                        color = accentColor, 
                        trackColor = colors.surfaceVariant.copy(alpha = 0.3f)
                    )
                }

                Spacer(Modifier.height(spacing.sm))
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(due.statusType)
                    if (due.type == DueType.Payable && due.subType != null) {
                        Surface(
                            shape = RoundedCornerShape(radius.xs),
                            color = if (due.subType == PayableSubType.Store) colors.accent.copy(alpha = 0.1f) else colors.primary.copy(alpha = 0.1f),
                            border = BorderStroke(0.5.dp, if (due.subType == PayableSubType.Store) colors.accent.copy(alpha = 0.2f) else colors.primary.copy(alpha = 0.2f))
                        ) {
                            Text(
                                text = if (due.subType == PayableSubType.Store) "Store" else "Individual",
                                modifier = Modifier.padding(horizontal = spacing.sm, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (due.subType == PayableSubType.Store) colors.accent else colors.primary
                            )
                        }
                    }
                    if (due.paymentHistory.isNotEmpty()) {
                        Text(
                            text = "• ${due.paymentHistory.size} payments",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                    }
                }
            }

            // Amount
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = due.remainingAmount.formatToBDT(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (due.isCompleted) colors.success else colors.textPrimary
                )
                Text(
                    text = if (due.isCompleted) "Setted" else "Remaining",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted
                )
            }
        }
    }
}

@Composable
fun StatusPill(status: DueStatus) {
    val colors = NexTheme.colors
    val radius = NexTheme.radius
    val spacing = NexTheme.spacing
    val color = when (status) { 
        DueStatus.Completed -> colors.success 
        DueStatus.Overdue -> colors.error 
        DueStatus.DueToday -> colors.warning 
        DueStatus.Partial -> colors.primary 
        DueStatus.Upcoming -> colors.textSecondary 
    }
    Surface(
        shape = RoundedCornerShape(radius.xs),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.15f))
    ) {
        Text(
            text = status.name.uppercase(),
            modifier = Modifier.padding(horizontal = spacing.sm, vertical = 2.dp),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
            color = color.copy(alpha = 0.8f),
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
fun DueSegmentedControl(pagerState: PagerState, receivableCount: Int, payableCount: Int) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius
    val scope = rememberCoroutineScope()
    Surface(
        modifier = Modifier
            .padding(horizontal = spacing.xxl, vertical = spacing.sm)
            .fillMaxWidth()
            .height(48.dp), 
        color = colors.surfaceVariant.copy(alpha = 0.3f), 
        shape = RoundedCornerShape(radius.md),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(spacing.xs)) {
            val tabWidth = maxWidth / 2
            
            // Moving Indicator
            Box(
                modifier = Modifier
                    .offset(x = tabWidth * (pagerState.currentPage + pagerState.currentPageOffsetFraction))
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(radius.sm))
                    .background(colors.primary)
            )

            Row(Modifier.fillMaxSize()) {
                TabPill(
                    label = "Receivables", 
                    count = receivableCount, 
                    isSelected = pagerState.currentPage == 0, 
                    onClick = { scope.launch { pagerState.animateScrollToPage(0) } }, 
                    modifier = Modifier.weight(1f)
                )
                TabPill(
                    label = "Payables", 
                    count = payableCount, 
                    isSelected = pagerState.currentPage == 1, 
                    onClick = { scope.launch { pagerState.animateScrollToPage(1) } }, 
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun TabPill(label: String, count: Int, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius
    val fg by animateColorAsState(if (isSelected) Color.White else colors.textSecondary, label = "tab_fg")
    Box(
        modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(radius.sm))
            .clickable(onClick = onClick), 
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium, color = fg)
            if (count > 0) {
                Surface(
                    color = (if (isSelected) Color.White else colors.primary).copy(alpha = 0.2f), 
                    shape = CircleShape
                ) {
                    Text(
                        text = count.toString(), 
                        modifier = Modifier.padding(horizontal = spacing.sm, vertical = 2.dp), 
                        style = MaterialTheme.typography.labelSmall, 
                        fontWeight = FontWeight.Bold, 
                        color = fg
                    )
                }
            }
        }
    }
}

@Composable
fun DueEmptyState(tab: Int, filter: String, onAddClick: () -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
            Icon(if (tab == 0) Icons.Default.Celebration else Icons.Default.CheckCircle, null, Modifier.size(64.dp), tint = colors.primary.copy(alpha = 0.2f))
            Text(if (filter == "All") { if (tab == 0) "No pending receivables" else "No pending payables" } else "No $filter dues", style = MaterialTheme.typography.titleMedium, color = colors.textSecondary, textAlign = TextAlign.Center)
            AppButton(
                onClick = onAddClick,
                containerColor = colors.primary.copy(alpha = 0.1f),
                contentColor = colors.primary
            ) {
                Icon(Icons.Default.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(spacing.sm)); Text("Add New Due", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ─── Grouped Due Model & Card ────────────────────────────────────────────────────

data class PersonDueGroup(
    val personId: Long,
    val dues: List<Due>,
    val totalRemaining: Double,
    val totalAmount: Double,
    val dueCount: Int,
    val hasOverdue: Boolean,
    val latestDueDate: Long
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GroupedDueCard(
    group: PersonDueGroup,
    person: NetworkEntity?,
    dueType: DueType,
    onClick: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius
    val accentColor = if (dueType == DueType.Receivable) colors.success else colors.warning
    val progress = if (group.totalAmount > 0) ((group.totalAmount - group.totalRemaining) / group.totalAmount).toFloat() else 0f

    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(radius.xl),
        color = colors.surface,
    ) {
        Row(
            modifier = Modifier.padding(spacing.itemGap),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            // Avatar with count badge
            Box {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(colors.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = person?.name?.take(1)?.uppercase() ?: "?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                }
                // Count badge
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = spacing.xs, y = (-4).dp),
                    shape = CircleShape,
                    color = accentColor
                ) {
                    Text(
                        text = "${group.dueCount}",
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            // Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = person?.name ?: "Unknown",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                    maxLines = 1
                )
                Text(
                    text = "${group.dueCount} dues • ${group.latestDueDate.getRelativeDate()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (group.hasOverdue) colors.error.copy(alpha = 0.8f) else colors.textMuted
                )
                Spacer(Modifier.height(spacing.sm))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape),
                    color = accentColor,
                    trackColor = colors.surfaceVariant.copy(alpha = 0.3f)
                )
            }

            // Total amount
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = group.totalRemaining.formatToBDT(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = "Total",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted
                )
            }
        }
    }
}
