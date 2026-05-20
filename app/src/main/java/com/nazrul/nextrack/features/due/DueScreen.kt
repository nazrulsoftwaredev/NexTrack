package com.nazrul.nextrack.features.due

import androidx.activity.ComponentActivity
import androidx.compose.animation.*
import androidx.compose.animation.core.*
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.*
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DueScreen(
    onNavigateToDetails: (Long) -> Unit,
    onNavigateToPersonDues: (Long, String) -> Unit = { _, _ -> },
    viewModel: DueViewModel = hiltViewModel(viewModelStoreOwner = LocalContext.current as ComponentActivity),
    initiallyShowAddDialog: Boolean = false
) {
    val payableGroups by viewModel.payableGroups.collectAsState()
    val receivableGroups by viewModel.receivableGroups.collectAsState()
    val peopleMap by viewModel.peopleMap.collectAsState()
    val peopleList by viewModel.peopleList.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val filterStatus by viewModel.filterStatus.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val startDate by viewModel.startDate.collectAsState()
    val endDate by viewModel.endDate.collectAsState()
    val receivableTotal by viewModel.receivableTotal.collectAsState()
    val payableTotal by viewModel.payableTotal.collectAsState()
    val overdueCount by viewModel.overdueCount.collectAsState()
    val activeReceivableCount by viewModel.activeReceivableCount.collectAsState()
    val activePayableCount by viewModel.activePayableCount.collectAsState()
    
    val pagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()
    
    var showAddDialog by remember { mutableStateOf(initiallyShowAddDialog) }
    var showQuickPanel by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var dueForQuickAction by remember { mutableStateOf<Due?>(null) }
    var dueToPay by remember { mutableStateOf<Due?>(null) }
    var dueToEdit by remember { mutableStateOf<Due?>(null) }
    var dueToDelete by remember { mutableStateOf<Due?>(null) }

    val netBalance = receivableTotal - payableTotal

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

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
        // Layered radial glow background matching Dashboard
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(400.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF1E3A8A).copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        radius = 600f
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .align(Alignment.TopEnd)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF7C3AED).copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        radius = 400f
                    )
                )
        )

        Column(modifier = Modifier.fillMaxSize()) {
            StaggeredEntrance(visible = showContent, index = 0) {
                DueHeroCard(netBalance, receivableTotal, payableTotal, overdueCount)
            }
            
            StaggeredEntrance(visible = showContent, index = 1) {
                DueSegmentedControl(
                    pagerState = pagerState,
                    receivableCount = activeReceivableCount,
                    payableCount = activePayableCount
                )
            }

            // Filter button + pills
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                com.nazrul.nextrack.core.ui.components.AppFilterPills(
                    pills = buildList {
                        filterStatus?.let { add(com.nazrul.nextrack.core.ui.components.FilterPill("Status: $it") { viewModel.setFilterStatus(null) }) }
                        if (searchQuery.isNotBlank()) add(com.nazrul.nextrack.core.ui.components.FilterPill("\"$searchQuery\"") { viewModel.setSearchQuery("") })
                        if (startDate != null || endDate != null) add(com.nazrul.nextrack.core.ui.components.FilterPill("Date filtered") { viewModel.setDateRange(null, null) })
                    },
                    onClearAll = { viewModel.clearFilters() },
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = { showQuickPanel = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.FlashOn, null, tint = Primary400, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { showAddDialog = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Add, null, tint = NexTheme.colors.textSecondary, modifier = Modifier.size(18.dp))
                    }
                    com.nazrul.nextrack.core.ui.components.AppFilterButton(
                        onClick = { showFilterSheet = true },
                        isActive = filterStatus != null || searchQuery.isNotBlank() || startDate != null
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
                    Column(Modifier.padding(20.dp)) { repeat(4) { SkeletonLoader(Modifier.fillMaxWidth().height(80.dp).padding(vertical = 6.dp), RoundedCornerShape(NexTheme.radius.md)) } }
                } else {
                    val groups = if (page == 0) receivableGroups else payableGroups
                    
                    if (groups.isEmpty()) DueEmptyState(page, filterStatus ?: "All") { showAddDialog = true }
                    else StaggeredEntrance(visible = showContent, index = 2) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(), 
                            contentPadding = PaddingValues(horizontal = NexTheme.spacing.xxl, vertical = 8.dp), 
                            verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.chipGap)
                        ) {
                            item(key = "header") {
                                Text(
                                    text = if (page == 0) "Expected Income" else "Outstanding Bills",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = NexTheme.colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = NexTheme.spacing.sm)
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
    }

    if (showFilterSheet) {
        DueFilterSheet(
            currentStatus = filterStatus,
            currentSearch = searchQuery,
            currentStartDate = startDate,
            currentEndDate = endDate,
            onApply = { status, search, start, end -> viewModel.setFilterStatus(status); viewModel.setSearchQuery(search); viewModel.setDateRange(start, end) },
            onDismiss = { showFilterSheet = false }
        )
    }

    if (showAddDialog) {
        if (pagerState.currentPage == 0) {
            AddReceivableModal(peopleList, { showAddDialog = false }) { id, amt, date, notes ->
                peopleList.find { it.id == id }?.let { viewModel.addDue(it, amt, date, DueType.Receivable, notes) }
                showAddDialog = false
            }
        } else {
            AddPayableModal(peopleList, { showAddDialog = false }) { id, amt, date, notes, subType ->
                peopleList.find { it.id == id }?.let { viewModel.addDue(it, amt, date, DueType.Payable, notes, subType) }
                showAddDialog = false
            }
        }
    }

    if (showQuickPanel) {
        QuickDueCreationPanel(
            peopleList = peopleList,
            currentTab = pagerState.currentPage,
            onDismiss = { showQuickPanel = false },
            onQuickAdd = { person, amount, type, subType ->
                viewModel.addDue(person, amount, System.currentTimeMillis() + 30L * 86400000, type, "", subType)
                showQuickPanel = false
            }
        )
    }
    dueToPay?.let { due -> RecordPaymentModal(due, wallets, { dueToPay = null }) { wId, amt -> viewModel.recordPayment(due, amt, wId); dueToPay = null } }
    dueForQuickAction?.let { due ->
        ModalBottomSheet(onDismissRequest = { dueForQuickAction = null }, containerColor = Neutral850) {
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
    Column(Modifier.fillMaxWidth().padding(24.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(person?.name ?: "Due Action", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Neutral100)
        HorizontalDivider(color = Neutral700)
        ListItem(headlineContent = { Text("View Details", color = Neutral200) }, leadingContent = { Icon(Icons.Default.Info, null, tint = Primary400) }, modifier = Modifier.clickable { onAction("view") })
        if (!due.isCompleted) {
            ListItem(headlineContent = { Text(if (due.type == DueType.Receivable) "Record Payment" else "Make Payment", color = Neutral200) }, leadingContent = { Icon(Icons.Default.Payments, null, tint = Success400) }, modifier = Modifier.clickable { onAction("pay") })
            ListItem(headlineContent = { Text("Edit Due", color = Neutral200) }, leadingContent = { Icon(Icons.Default.Edit, null, tint = Accent400) }, modifier = Modifier.clickable { onAction("edit") })
        }
        ListItem(headlineContent = { Text("Delete", color = Error400) }, leadingContent = { Icon(Icons.Default.Delete, null, tint = Error400) }, modifier = Modifier.clickable { onAction("delete") })
        Spacer(Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditDueModal(due: Due, onDismiss: () -> Unit, onSave: (Due) -> Unit) {
    var amount by remember { mutableStateOf(due.totalAmount.toLong().toString()) }
    var notes by remember { mutableStateOf(due.notes) }

    com.nazrul.nextrack.core.ui.components.AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().padding(24.dp).navigationBarsPadding().imePadding(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text("Edit Due", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)

            com.nazrul.nextrack.core.ui.components.AppTextField(
                value = amount, onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) amount = it },
                label = "Total Amount (৳)", modifier = Modifier.fillMaxWidth(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
            )

            com.nazrul.nextrack.core.ui.components.AppTextField(
                value = notes, onValueChange = { notes = it },
                label = "Notes", modifier = Modifier.fillMaxWidth()
            )

            Text("Paid: ৳${due.paidAmount.toLong()} / ৳${due.totalAmount.toLong()}", style = MaterialTheme.typography.bodySmall, color = Neutral500)

            Spacer(Modifier.height(4.dp))
            com.nazrul.nextrack.core.ui.components.AppButton(
                text = "Save Changes",
                onClick = {
                    val newAmount = amount.toDoubleOrNull() ?: due.totalAmount
                    onSave(due.copy(totalAmount = newAmount.coerceAtLeast(due.paidAmount), notes = notes))
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = (amount.toDoubleOrNull() ?: 0.0) > 0
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun DueHeroCard(netBalance: Double, receivableTotal: Double, payableTotal: Double, overdueCount: Int) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NexTheme.spacing.xxl)
            .padding(top = NexTheme.spacing.screenPadding, bottom = NexTheme.spacing.md), 
        shape = RoundedCornerShape(NexTheme.radius.xl),
        color = NexTheme.colors.background.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f))
    ) {
        Column(Modifier.padding(NexTheme.spacing.xxl)) {
            // Net balance — main headline
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(
                        text = if (netBalance >= 0) "People owe you" else "You owe",
                        style = MaterialTheme.typography.labelMedium,
                        color = NexTheme.colors.textSecondary
                    )
                    Text(
                        text = "৳%,.0f".format(netBalance.absoluteValue),
                        style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = (-0.5).sp),
                        color = if (netBalance >= 0) NexTheme.colors.success else NexTheme.colors.error,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (overdueCount > 0) {
                    Surface(color = Error400.copy(alpha = 0.1f), shape = RoundedCornerShape(8.dp)) {
                        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.ErrorOutline, null, tint = Error400, modifier = Modifier.size(12.dp))
                            Text("$overdueCount", style = MaterialTheme.typography.labelSmall, color = Error400, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Receivable | Payable — single compact row
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Success400))
                    Text("Receivable", style = MaterialTheme.typography.labelSmall, color = NexTheme.colors.textMuted)
                    Text(receivableTotal.formatToBDT(), style = MaterialTheme.typography.labelLarge, color = Success400, fontWeight = FontWeight.SemiBold)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Warning400))
                    Text("Payable", style = MaterialTheme.typography.labelSmall, color = NexTheme.colors.textMuted)
                    Text(payableTotal.formatToBDT(), style = MaterialTheme.typography.labelLarge, color = Warning400, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DueCard(due: Due, person: NetworkEntity?, onClick: () -> Unit, onLongClick: () -> Unit) {
    val accentColor = if (due.type == DueType.Receivable) Success400 else Warning400
    val relativeDate = remember(due.dueDate) { due.dueDate.getRelativeDate() }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick), 
        shape = RoundedCornerShape(NexTheme.radius.xl),
        color = NexTheme.colors.surface.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f))
    ) {
        Row(
            modifier = Modifier.padding(NexTheme.spacing.itemGap),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.md)
        ) {
            // Avatar with Status
            Box {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(NexTheme.colors.surfaceVariant),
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
                        .background(NexTheme.colors.background)
                        .align(Alignment.BottomEnd)
                        .padding(1.5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(if (due.statusType == DueStatus.Overdue) NexTheme.colors.error else accentColor)
                    )
                }
            }

            // Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = person?.name ?: "Unknown",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = NexTheme.colors.textPrimary,
                    maxLines = 1
                )
                
                Text(
                    text = relativeDate,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (due.statusType == DueStatus.Overdue) NexTheme.colors.error.copy(alpha = 0.8f) else NexTheme.colors.textMuted
                )

                if (!due.isCompleted) {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { due.progress }, 
                        modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape), 
                        color = accentColor, 
                        trackColor = NexTheme.colors.surfaceVariant.copy(alpha = 0.3f)
                    )
                }

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(due.statusType)
                    if (due.type == DueType.Payable && due.subType != null) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (due.subType == PayableSubType.Store) Accent400.copy(alpha = 0.1f) else Primary400.copy(alpha = 0.1f),
                            border = BorderStroke(0.5.dp, if (due.subType == PayableSubType.Store) Accent400.copy(alpha = 0.2f) else Primary400.copy(alpha = 0.2f))
                        ) {
                            Text(
                                text = if (due.subType == PayableSubType.Store) "Store" else "Individual",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (due.subType == PayableSubType.Store) Accent400 else Primary400
                            )
                        }
                    }
                    if (due.paymentHistory.isNotEmpty()) {
                        Text(
                            text = "• ${due.paymentHistory.size} payments",
                            style = MaterialTheme.typography.labelSmall,
                            color = NexTheme.colors.textMuted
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
                    color = if (due.isCompleted) NexTheme.colors.success else NexTheme.colors.textPrimary
                )
                Text(
                    text = if (due.isCompleted) "Setted" else "Remaining",
                    style = MaterialTheme.typography.labelMedium,
                    color = NexTheme.colors.textMuted
                )
            }
        }
    }
}

@Composable
fun StatusPill(status: DueStatus) {
    val color = when (status) { 
        DueStatus.Completed -> Success400 
        DueStatus.Overdue -> Error400 
        DueStatus.DueToday -> Warning400 
        DueStatus.Partial -> Primary400 
        DueStatus.Upcoming -> Neutral400 
    }
    Surface(
        shape = RoundedCornerShape(NexTheme.radius.xs),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.15f))
    ) {
        Text(
            text = status.name.uppercase(),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
            color = color.copy(alpha = 0.8f),
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
fun DueSegmentedControl(pagerState: PagerState, receivableCount: Int, payableCount: Int) {
    val scope = rememberCoroutineScope()
    Surface(
        modifier = Modifier
            .padding(horizontal = NexTheme.spacing.xxl, vertical = NexTheme.spacing.sm)
            .fillMaxWidth()
            .height(48.dp), 
        color = NexTheme.colors.surfaceVariant.copy(alpha = 0.3f), 
        shape = RoundedCornerShape(NexTheme.radius.md),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.02f))
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val tabWidth = maxWidth / 2
            
            // Moving Indicator
            Box(
                modifier = Modifier
                    .offset(x = tabWidth * (pagerState.currentPage + pagerState.currentPageOffsetFraction))
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(NexTheme.radius.sm))
                    .background(NexTheme.colors.primary)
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
    val fg by animateColorAsState(if (isSelected) Color.White else NexTheme.colors.textSecondary, label = "tab_fg")
    Box(
        modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(NexTheme.radius.sm))
            .clickable(onClick = onClick), 
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium, color = fg)
            if (count > 0) {
                Surface(
                    color = (if (isSelected) Color.White else NexTheme.colors.primary).copy(alpha = 0.2f), 
                    shape = CircleShape
                ) {
                    Text(
                        text = count.toString(), 
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), 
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
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Icon(if (tab == 0) Icons.Default.Celebration else Icons.Default.CheckCircle, null, Modifier.size(64.dp), tint = Primary500.copy(alpha = 0.2f))
            Text(if (filter == "All") { if (tab == 0) "No pending receivables" else "No pending payables" } else "No $filter dues", style = MaterialTheme.typography.titleMedium, color = Neutral400, textAlign = TextAlign.Center)
            Button(onClick = onAddClick, shape = RoundedCornerShape(NexTheme.radius.sm), colors = ButtonDefaults.buttonColors(containerColor = Primary500.copy(alpha = 0.1f), contentColor = Primary400)) {
                Icon(Icons.Default.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Add New Due", fontWeight = FontWeight.Bold)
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
    val accentColor = if (dueType == DueType.Receivable) Success400 else Warning400
    val progress = if (group.totalAmount > 0) ((group.totalAmount - group.totalRemaining) / group.totalAmount).toFloat() else 0f

    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(NexTheme.radius.xl),
        color = NexTheme.colors.surface.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f))
    ) {
        Row(
            modifier = Modifier.padding(NexTheme.spacing.itemGap),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.md)
        ) {
            // Avatar with count badge
            Box {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(NexTheme.colors.surfaceVariant),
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
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp),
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
                    color = NexTheme.colors.textPrimary,
                    maxLines = 1
                )
                Text(
                    text = "${group.dueCount} dues • ${group.latestDueDate.getRelativeDate()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (group.hasOverdue) NexTheme.colors.error.copy(alpha = 0.8f) else NexTheme.colors.textMuted
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape),
                    color = accentColor,
                    trackColor = NexTheme.colors.surfaceVariant.copy(alpha = 0.3f)
                )
            }

            // Total amount
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = group.totalRemaining.formatToBDT(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = NexTheme.colors.textPrimary
                )
                Text(
                    text = "Total",
                    style = MaterialTheme.typography.labelMedium,
                    color = NexTheme.colors.textMuted
                )
            }
        }
    }
}

// ─── Quick Due Creation Panel ────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickDueCreationPanel(
    peopleList: List<NetworkEntity>,
    currentTab: Int,
    onDismiss: () -> Unit,
    onQuickAdd: (person: NetworkEntity, amount: Double, type: DueType, subType: PayableSubType?) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var selectedPerson by remember { mutableStateOf<NetworkEntity?>(null) }
    val recentPeople = remember(peopleList) { peopleList.take(6) }

    com.nazrul.nextrack.core.ui.components.AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().padding(24.dp).navigationBarsPadding().imePadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Quick Add Due", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)

            // Quick person selection — tap to select
            Text("Select Person", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.5f))
            androidx.compose.foundation.lazy.LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(recentPeople, key = { it.id }) { person ->
                    val isSelected = selectedPerson?.id == person.id
                    Surface(
                        onClick = { selectedPerson = person },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) Primary.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f),
                        border = BorderStroke(1.dp, if (isSelected) Primary.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.1f))
                    ) {
                        Text(
                            person.name.split(" ").first(),
                            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) Primary else Color.White.copy(alpha = 0.7f),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            // Quick amount buttons
            Text("Amount", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.5f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("500", "1000", "2000", "5000").forEach { preset ->
                    val isSelected = amount == preset
                    Surface(
                        onClick = { amount = preset },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) Primary.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f),
                        border = BorderStroke(1.dp, if (isSelected) Primary.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.1f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            "৳$preset",
                            Modifier.padding(vertical = 12.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) Primary else Color.White.copy(alpha = 0.7f),
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Custom amount
            com.nazrul.nextrack.core.ui.components.AppTextField(
                value = amount,
                onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) amount = it },
                label = "Or enter amount",
                placeholder = "0",
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
            )

            // Add button
            val type = if (currentTab == 0) DueType.Receivable else DueType.Payable
            val subType = if (currentTab == 1) PayableSubType.Individual else null
            com.nazrul.nextrack.core.ui.components.AppButton(
                text = "Add Due",
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    selectedPerson?.let { if (amt > 0) onQuickAdd(it, amt, type, subType) }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = selectedPerson != null && (amount.toDoubleOrNull() ?: 0.0) > 0
            )

            Spacer(Modifier.height(8.dp))
        }
    }
}
