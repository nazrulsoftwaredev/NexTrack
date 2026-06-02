package com.nazrul.nextrack.features.due

import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nazrul.nextrack.core.domain.model.Due
import com.nazrul.nextrack.core.domain.model.DueType
import com.nazrul.nextrack.core.ui.components.AppBottomSheet
import com.nazrul.nextrack.core.ui.components.AppFAB
import com.nazrul.nextrack.core.ui.components.AppFilterPills
import com.nazrul.nextrack.core.ui.components.AppFilterButton
import com.nazrul.nextrack.core.ui.components.AppSearchBar
import com.nazrul.nextrack.core.ui.components.DeleteConfirmDialog
import com.nazrul.nextrack.core.ui.components.FilterPill
import com.nazrul.nextrack.core.ui.components.StaggeredEntrance
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.common.RecordPaymentModal
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

@OptIn(
    ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class
)
@Composable
fun DueScreen(
    onNavigateToDetails: (Long) -> Unit,
    onNavigateToPersonDues: (Long, String) -> Unit = { _, _ -> },
    onNavigateToEdit: (Long) -> Unit = {},
    onNavigateToAddReceivable: () -> Unit = {},
    onNavigateToAddPayable: () -> Unit = {},
    viewModel: DueViewModel = hiltViewModel(
        viewModelStoreOwner = LocalContext.current as ComponentActivity
    )
) {

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    val peopleMap by viewModel.peopleMap.collectAsStateWithLifecycle()
    val wallets by viewModel.wallets.collectAsStateWithLifecycle()


    val activeReceivableCount by viewModel.activeReceivableCount.collectAsStateWithLifecycle()
    val activePayableCount by viewModel.activePayableCount.collectAsStateWithLifecycle()

    val filterStatus by viewModel.filterStatus.collectAsStateWithLifecycle()
    val currentSearch by viewModel.searchQuery.collectAsStateWithLifecycle()

    val startDate by viewModel.startDate.collectAsStateWithLifecycle()
    val endDate by viewModel.endDate.collectAsStateWithLifecycle()

    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

    val pagerState = rememberPagerState(pageCount = { 2 })

    var localSearchQuery by rememberSaveable {
        mutableStateOf("")
    }

    LaunchedEffect(localSearchQuery) {
        viewModel.setSearchQuery(localSearchQuery)
    }

    var showFilterSheet by remember {
        mutableStateOf(false)
    }

    var dueForQuickAction by remember {
        mutableStateOf<Due?>(null)
    }

    var dueToPay by remember {
        mutableStateOf<Due?>(null)
    }

    var dueToDelete by remember {
        mutableStateOf<Due?>(null)
    }

    var showContent by rememberSaveable {
        mutableStateOf(false)
    }

    LaunchedEffect(Unit) {
        viewModel.navigateToDue.collect {
            onNavigateToDetails(it)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.triggerAddModal.collect {
            if (pagerState.currentPage == 0) onNavigateToAddReceivable()
            else onNavigateToAddPayable()
        }
    }

    LaunchedEffect(isLoading) {
        if (!isLoading && !showContent) {
            delay(80)
            showContent = true
        }
    }

    val receivableGroups by viewModel.receivableGroups.collectAsStateWithLifecycle()
    val payableGroups by viewModel.payableGroups.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {

        Column(
            modifier = Modifier.fillMaxSize()
        ) {

            StaggeredEntrance(
                visible = showContent, index = 0
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenPadding, vertical = spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    AppSearchBar(
                        query = localSearchQuery,
                        onQueryChange = { localSearchQuery = it },
                        placeholder = "Search dues...",
                        modifier = Modifier.weight(1f)
                    )
                    AppFilterButton(
                        onClick = { showFilterSheet = true },
                        isActive = filterStatus != null || currentSearch.isNotBlank() || startDate != null || endDate != null
                    )
                }
            }

            // Active filter pills
            val activePills = buildList {
                if (currentSearch.isNotBlank()) add(FilterPill("\"$currentSearch\"") { localSearchQuery = ""; viewModel.setSearchQuery("") })
                if (filterStatus != null) add(FilterPill(filterStatus!!) { viewModel.setFilterStatus(null) })
                if (startDate != null || endDate != null) add(FilterPill("Date range") { viewModel.setDateRange(null, null) })
            }
            if (activePills.isNotEmpty()) {
                AppFilterPills(
                    pills = activePills,
                    onClearAll = { localSearchQuery = ""; viewModel.clearFilters() }
                )
            }

            StaggeredEntrance(
                visible = showContent, index = 1
            ) {
                DueTabs(
                    pagerState = pagerState,
                    receivableCount = activeReceivableCount,
                    payableCount = activePayableCount
                )
            }

            HorizontalPager(
                state = pagerState, modifier = Modifier.weight(1f)
            ) { page ->

                if (isLoading) {

                    LoadingState()

                } else {

                    val groups = if (page == 0) receivableGroups
                    else payableGroups

                    if (groups.isEmpty()) {

                        DueEmptyState(
                            tab = page, onAddClick = {
                                if (pagerState.currentPage == 0) onNavigateToAddReceivable()
                                else onNavigateToAddPayable()
                            })

                    } else {

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(
                                horizontal = spacing.screenPadding, vertical = spacing.md
                            ), verticalArrangement = Arrangement.spacedBy(spacing.md)
                        ) {

                            item {
                                Text(
                                    text = if (page == 0) {
                                        "Expected Income"
                                    } else {
                                        "Outstanding Bills"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            items(
                                items = groups, key = { it.personId }) { group ->

                                val person = peopleMap[group.personId]

                                if (group.dueCount == 1) {

                                    val due = group.dues.first()

                                    ProfessionalDueCard(due = due, person = person, onClick = {
                                        onNavigateToDetails(due.id)
                                    }, onLongClick = {
                                        dueForQuickAction = due
                                    })

                                } else {

                                    ProfessionalGroupedDueCard(
                                        group = group, person = person, dueType = if (page == 0) {
                                            DueType.Receivable
                                        } else {
                                            DueType.Payable
                                        }, onClick = {
                                            onNavigateToPersonDues(
                                                group.personId, if (page == 0) "Receivable"
                                                else "Payable"
                                            )
                                        })
                                }
                            }

                            item {
                                Spacer(
                                    modifier = Modifier.height(140.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        AppFAB(
            onClick = {
                if (pagerState.currentPage == 0) onNavigateToAddReceivable()
                else onNavigateToAddPayable()
            },
            icon = Icons.Default.Add,
            label = "Add Due",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = spacing.lg, bottom = 92.dp
                )
        )
    }

    // FILTER SHEET

    if (showFilterSheet) {
        DueFilterSheet(
            currentStatus = filterStatus,
            currentSearch = currentSearch,
            currentStartDate = startDate,
            currentEndDate = endDate,
            onApply = { status, search, start, end ->
                localSearchQuery = search
                viewModel.applyFilter(
                    status, search, start, end
                )
            },
            onDismiss = {
                showFilterSheet = false
            })
    }

    // ADD DIALOG (Removed, handled by navigation)

    // PAYMENT

    dueToPay?.let { due ->

        RecordPaymentModal(
            due = due, wallets = wallets, onDismiss = {
                dueToPay = null
            }) { walletId, amount ->

            viewModel.recordPayment(
                due = due, amount = amount, walletId = walletId
            )

            dueToPay = null
        }
    }

    // QUICK ACTIONS

    dueForQuickAction?.let { due ->

        AppBottomSheet(
            onDismissRequest = {
                dueForQuickAction = null
            }) {

            QuickDueActions(
                due = due, person = peopleMap[due.networkEntityId]
            ) { action ->

                dueForQuickAction = null

                when (action) {

                    "pay" -> dueToPay = due

                    "view" -> onNavigateToDetails(due.id)

                    "edit" -> onNavigateToEdit(due.id)

                    "delete" -> dueToDelete = due
                }
            }
        }
    }

    // DELETE

    dueToDelete?.let { due ->

        DeleteConfirmDialog(
            title = "Delete Due?",
            message = "This due and payment history will be permanently removed.",
            onConfirm = {
                viewModel.deleteDue(due)
                dueToDelete = null
            },
            onDismiss = {
                dueToDelete = null
            })
    }
}

@Composable
fun DueOverviewCard(
    netBalance: Double, receivableTotal: Double, payableTotal: Double, overdueCount: Int
) {

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val balanceColor = if (netBalance >= 0) colors.success
    else colors.error

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = spacing.screenPadding, vertical = spacing.lg
            ),
        shape = RoundedCornerShape(radius.xl),
        color = colors.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(
            1.dp, colors.border.copy(alpha = 0.5f)
        )
    ) {

        Column(
            modifier = Modifier.padding(spacing.xl)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {

                Column {

                    Text(
                        text = if (netBalance >= 0) {
                            "Net Receivable"
                        } else {
                            "Net Payable"
                        }, style = MaterialTheme.typography.labelLarge, color = colors.textSecondary
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    AnimatedContent(
                        targetState = netBalance, transitionSpec = {
                            fadeIn(
                                animationSpec = tween(220)
                            ) togetherWith fadeOut(
                                animationSpec = tween(220)
                            )
                        }, label = "balance_animation"
                    ) { amount ->

                        Text(
                            text = amount.absoluteValue.formatToBDT(),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = balanceColor
                        )
                    }
                }

                if (overdueCount > 0) {

                    Surface(
                        shape = RoundedCornerShape(radius.md),
                        color = colors.error.copy(alpha = 0.12f)
                    ) {

                        Row(
                            modifier = Modifier.padding(
                                horizontal = spacing.sm, vertical = 6.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {

                            Icon(
                                Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = colors.error,
                                modifier = Modifier.size(16.dp)
                            )

                            Text(
                                text = "$overdueCount overdue",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.error
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.xl))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.md)
            ) {

                SummaryMiniCard(
                    modifier = Modifier.weight(1f),
                    title = "Receivable",
                    amount = receivableTotal.formatToBDT(),
                    color = colors.success
                )

                SummaryMiniCard(
                    modifier = Modifier.weight(1f),
                    title = "Payable",
                    amount = payableTotal.formatToBDT(),
                    color = colors.warning
                )
            }
        }
    }
}

@Composable
private fun SummaryMiniCard(
    modifier: Modifier = Modifier, title: String, amount: String, color: Color
) {

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(radius.lg),
        color = color.copy(alpha = 0.08f)
    ) {

        Column(
            modifier = Modifier.padding(spacing.md)
        ) {

            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = amount,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
private fun DueTabs(
    pagerState: PagerState, receivableCount: Int, payableCount: Int
) {

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val scope = rememberCoroutineScope()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenPadding),
        shape = RoundedCornerShape(radius.lg),
        color = colors.surfaceVariant.copy(alpha = 0.3f)
    ) {

        Row(
            modifier = Modifier.padding(4.dp)
        ) {

            ProfessionalTab(
                modifier = Modifier.weight(1f),
                title = "Receivable",
                count = receivableCount,
                selected = pagerState.currentPage == 0,
                onClick = {
                    scope.launch {
                        pagerState.animateScrollToPage(0)
                    }
                })

            ProfessionalTab(
                modifier = Modifier.weight(1f),
                title = "Payable",
                count = payableCount,
                selected = pagerState.currentPage == 1,
                onClick = {
                    scope.launch {
                        pagerState.animateScrollToPage(1)
                    }
                })
        }
    }
}

@Composable
private fun ProfessionalTab(
    modifier: Modifier = Modifier, title: String, count: Int, selected: Boolean, onClick: () -> Unit
) {

    val colors = NexTheme.colors
    NexTheme.spacing
    val radius = NexTheme.radius

    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            colors.primary
        } else {
            Color.Transparent
        }, label = "tab_color"
    )

    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            colors.textOnPrimary
        } else {
            colors.textSecondary
        }, label = "tab_content"
    )

    Surface(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(radius.md))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(radius.md),
        color = containerColor
    ) {

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )

            if (count > 0) {

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = CircleShape, color = contentColor.copy(alpha = 0.16f)
                ) {

                    Text(
                        text = count.toString(),
                        modifier = Modifier.padding(
                            horizontal = 8.dp, vertical = 2.dp
                        ),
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
fun DueActiveFilters(
    filterStatus: String?,
    currentSearch: String,
    startDate: Long?,
    endDate: Long?,
    onClearSearch: () -> Unit,
    onClearStatus: () -> Unit,
    onClearDate: () -> Unit,
    onClearAll: () -> Unit,
    onShowFilter: () -> Unit
) {
    val pills = buildList {
        if (currentSearch.isNotBlank()) add(FilterPill("\"$currentSearch\"", onClearSearch))
        if (filterStatus != null) add(FilterPill(filterStatus, onClearStatus))
        if (startDate != null || endDate != null) add(FilterPill("Date range", onClearDate))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        AppFilterButton(
            onClick = onShowFilter,
            isActive = pills.isNotEmpty()
        )
        if (pills.isNotEmpty()) {
            AppFilterPills(
                pills = pills,
                onClearAll = onClearAll,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
