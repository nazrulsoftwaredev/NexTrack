package com.nazrul.nextrack.features.work.details

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.tooling.preview.Preview
import com.nazrul.nextrack.core.domain.model.Due
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.model.WorkLogStep
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppChip
import com.nazrul.nextrack.core.ui.components.AppOutlinedButton
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.components.items.AppTransactionItem
import com.nazrul.nextrack.core.ui.theme.NexColors
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme
import com.nazrul.nextrack.features.common.AddProjectExpenseModal
import com.nazrul.nextrack.features.common.RecordPaymentModal
import com.nazrul.nextrack.features.dashboard.components.SectionHeader
import com.nazrul.nextrack.features.dashboard.formatToBDT
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material.icons.filled.CalendarMonth

private fun statusColor(
    status: String, colors: NexColors
): Color = when (status) {

    "Pending" -> colors.warning
    "Confirmed" -> colors.accent
    "In Progress" -> colors.primary
    "Completed" -> colors.success
    "Cancelled" -> colors.error
    else -> colors.textMuted
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkDetailsScreen(
    onBack: () -> Unit,
    onNavigateToEdit: ((Long) -> Unit)? = null,
    onNavigateToFinish: ((Long) -> Unit)? = null,
    viewModel: ProjectDetailsViewModel = hiltViewModel()
) {

    val project by viewModel.project.collectAsStateWithLifecycle()
    val client by viewModel.client.collectAsStateWithLifecycle()
    val steps by viewModel.steps.collectAsStateWithLifecycle()
    val transactions by viewModel.projectTransactions.collectAsStateWithLifecycle()
    val wallets by viewModel.wallets.collectAsStateWithLifecycle()
    val projectDues by viewModel.projectDues.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {

        viewModel.showFinishModal.collect {

            viewModel.project.value?.let { project ->
                onNavigateToFinish?.invoke(project.id)
            }
        }
    }

    WorkDetailsContent(
        project = project,
        client = client,
        steps = steps,
        transactions = transactions,
        wallets = wallets,
        projectDues = projectDues,
        onBack = onBack,
        onNavigateToEdit = onNavigateToEdit,
        onNavigateToFinish = onNavigateToFinish,
        onAddExpense = viewModel::addExpense,
        onRecordPayment = viewModel::recordPayment,
        onToggleStep = viewModel::toggleStep,
        onUpdateStatus = viewModel::updateStatus,
        onDeleteProject = { onSuccess -> viewModel.deleteProject(onSuccess) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkDetailsContent(
    project: WorkLog?,
    client: NetworkEntity?,
    steps: List<WorkLogStep>,
    transactions: List<Transaction>,
    wallets: List<Wallet>,
    projectDues: List<Due>,
    onBack: () -> Unit,
    onNavigateToEdit: ((Long) -> Unit)? = null,
    onNavigateToFinish: ((Long) -> Unit)? = null,
    onAddExpense: (Double, String, Long, String) -> Unit,
    onRecordPayment: (Double, Long, String) -> Unit,
    onToggleStep: (WorkLogStep) -> Unit,
    onUpdateStatus: (String) -> Unit,
    onDeleteProject: (() -> Unit) -> Unit
) {

    var showExpenseModal by remember { mutableStateOf(false) }
    var showPaymentModal by remember { mutableStateOf(false) }
    var showEditSheet by remember { mutableStateOf(false) }

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    NexTrackScaffold(topBar = {

        AppTopBar(title = project?.title ?: "", navigationIcon = {

            IconButton(
                onClick = onBack
            ) {

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = colors.textPrimary
                )
            }
        }, actions = {

            FilledTonalIconButton(
                onClick = {

                    if (onNavigateToEdit != null) {
                        project?.let {
                            onNavigateToEdit(it.id)
                        }
                    } else {
                        showEditSheet = true
                    }
                },
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = colors.primary.copy(alpha = 0.12f)
                )
            ) {

                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = colors.primary
                )
            }
        })
    }, bottomBar = {
        project?.let { p ->
            if (p.progress >= 100 && p.status != "Completed") {
                Surface(
                    color = colors.surface,
                    shadowElevation = 8.dp,
                    shape = RoundedCornerShape(topStart = NexTheme.radius.xl, topEnd = NexTheme.radius.xl)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenPadding, vertical = spacing.md)
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        Text(
                            text = "All milestones completed successfully!",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.md)
                        ) {
                            AppButton(
                                text = "Finish Project",
                                onClick = { onNavigateToFinish?.invoke(p.id) },
                                modifier = Modifier.weight(1.2f),
                                containerColor = colors.primary
                            )
                            if (!p.isFullyPaid) {
                                AppOutlinedButton(
                                    text = "Payment",
                                    onClick = { showPaymentModal = true },
                                    modifier = Modifier.weight(0.8f)
                                )
                            }
                            AppOutlinedButton(
                                text = "Expense",
                                onClick = { showExpenseModal = true },
                                modifier = Modifier.weight(0.8f)
                            )
                        }
                    }
                }
            } else if (p.status == "Confirmed" || p.status == "In Progress") {
                Surface(
                    color = colors.surface,
                    shadowElevation = 8.dp,
                    shape = RoundedCornerShape(topStart = NexTheme.radius.xl, topEnd = NexTheme.radius.xl)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenPadding, vertical = spacing.md)
                            .navigationBarsPadding(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.md)
                    ) {
                        if (!p.isFullyPaid) {
                            AppButton(
                                text = "Payment",
                                onClick = { showPaymentModal = true },
                                modifier = Modifier.weight(1f),
                                containerColor = colors.primary
                            )
                        }
                        AppOutlinedButton(
                            text = "Expense",
                            onClick = { showExpenseModal = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }) { padding ->

        project?.let { p ->

            val sColor = statusColor(
                p.status, colors
            )

            val progress = remember(p.progress) {
                p.progress / 100f
            }

            val totalExpense = remember(transactions) {
                transactions.filter { it.type == "Expense" }.sumOf { it.amount }
            }

            val totalIncome = remember(transactions) {
                transactions.filter { it.type == "Income" }.sumOf { it.amount }
            }

            val profit = remember(
                totalIncome, totalExpense
            ) {
                totalIncome - totalExpense
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(spacing.sectionGap)
            ) {

                /**
                 * HERO HEADER & QUICK FINANCIAL STATS (Redesigned Unified Card)
                 */
                item {

                    Column(
                        modifier = Modifier.padding(horizontal = spacing.screenPadding)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(NexTheme.radius.xl),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.borderSubtle),
                            tonalElevation = NexTheme.elevation.xs
                        ) {

                            Column(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // 1. HEADER (Gradient Background matching status)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            brush = Brush.verticalGradient(
                                                colors = listOf(
                                                    sColor, sColor.copy(alpha = 0.85f)
                                                )
                                            )
                                        )
                                        .padding(horizontal = 20.dp, vertical = 24.dp)
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        // Status & Priority Pills Row
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // Status Pill
                                            Surface(
                                                shape = RoundedCornerShape(NexTheme.radius.pill),
                                                color = Color.White.copy(alpha = 0.2f)
                                            ) {
                                                Text(
                                                    text = p.status,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xxs)
                                                )
                                            }

                                            // Priority Badge
                                            val priorityColor = when (p.priority) {
                                                "Low" -> colors.priorityLow
                                                "Medium" -> colors.priorityMedium
                                                "High" -> colors.priorityHigh
                                                "Critical" -> colors.priorityCritical
                                                else -> colors.textMuted
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(NexTheme.radius.pill),
                                                color = Color.White.copy(alpha = 0.2f)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xxs),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(8.dp)
                                                            .clip(CircleShape)
                                                            .background(priorityColor)
                                                    )
                                                    Text(
                                                        text = "${p.priority} Priority",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }

                                        // Title
                                        Text(
                                            text = p.title,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        // Category
                                        if (p.category.isNotBlank()) {
                                            Text(
                                                text = p.category,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = Color.White.copy(alpha = 0.85f)
                                            )
                                        }

                                        // Meta Data Row (Date and Location)
                                        val projectDateStr = remember(p.date) {
                                            SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(p.date))
                                        }
                                        val timeRangeStr = remember(p.startTime, p.endTime) {
                                            val start = p.startTime
                                            val end = p.endTime
                                            if (start != null && end != null && start > 0 && end > 0) {
                                                val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
                                                "${timeFormat.format(Date(start))} - ${timeFormat.format(Date(end))}"
                                            } else null
                                        }
                                        val displayDate = remember(projectDateStr, timeRangeStr) {
                                            if (timeRangeStr != null) "$projectDateStr • $timeRangeStr" else projectDateStr
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(spacing.md),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CalendarMonth,
                                                    contentDescription = null,
                                                    tint = Color.White.copy(alpha = 0.9f),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = displayDate,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color = Color.White.copy(alpha = 0.9f)
                                                )
                                            }

                                            if (p.location.isNotBlank()) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Place,
                                                        contentDescription = null,
                                                        tint = Color.White.copy(alpha = 0.9f),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = p.location,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Medium,
                                                        color = Color.White.copy(alpha = 0.9f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // 2. BODY CONTENT (Standard Surface color background)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 24.dp),
                                    verticalArrangement = Arrangement.spacedBy(18.dp)
                                ) {
                                    // Progress Section
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(spacing.xs)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Completion Progress",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.textSecondary
                                            )
                                            Text(
                                                text = "${p.progress}%",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.primary
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { progress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(CircleShape),
                                            color = colors.primary,
                                            trackColor = colors.borderSubtle
                                        )
                                    }

                                    // Client Card (Nested design)
                                    client?.let { c ->
                                        Surface(
                                            shape = RoundedCornerShape(NexTheme.radius.md),
                                            color = colors.surfaceSecondary,
                                            border = BorderStroke(1.dp, colors.borderSubtle),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(spacing.xxs)
                                            ) {
                                                Text(
                                                    text = "CLIENT",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.textMuted
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Person,
                                                            contentDescription = null,
                                                            tint = colors.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Text(
                                                            text = c.name,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = colors.textPrimary
                                                        )
                                                    }
                                                    if (c.phone.isNotBlank()) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Phone,
                                                                contentDescription = null,
                                                                tint = colors.textSecondary,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Text(
                                                                text = c.phone,
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                color = colors.textSecondary
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Status/Timeline stamps Section
                                    val statusTimeFormatter = remember {
                                        SimpleDateFormat("dd MMM yyyy, h:mm a", Locale.getDefault())
                                    }
                                    val confirmedStr = remember(p.confirmedAt) {
                                        p.confirmedAt?.let { statusTimeFormatter.format(Date(it)) }
                                    }
                                    val cancelledStr = remember(p.cancelledAt) {
                                        p.cancelledAt?.let { statusTimeFormatter.format(Date(it)) }
                                    }
                                    val startedStr = remember(p.startTime) {
                                        p.startTime?.let { statusTimeFormatter.format(Date(it)) }
                                    }
                                    val completedStr = remember(p.endTime) {
                                        p.endTime?.let { statusTimeFormatter.format(Date(it)) }
                                    }

                                    if (confirmedStr != null || startedStr != null || completedStr != null || cancelledStr != null) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(spacing.xs)
                                        ) {
                                            Text(
                                                text = "TIMELINE",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.textMuted
                                            )
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                                                modifier = Modifier.padding(horizontal = spacing.xxs)
                                            ) {
                                                confirmedStr?.let {
                                                    TimelineStampRow(
                                                        title = "Confirmed",
                                                        timestamp = it,
                                                        icon = Icons.Default.CheckCircle,
                                                        iconColor = colors.accent
                                                    )
                                                }
                                                startedStr?.let {
                                                    TimelineStampRow(
                                                        title = "Started",
                                                        timestamp = it,
                                                        icon = Icons.Default.PlayArrow,
                                                        iconColor = colors.primary
                                                    )
                                                }
                                                completedStr?.let {
                                                    TimelineStampRow(
                                                        title = "Completed",
                                                        timestamp = it,
                                                        icon = Icons.Default.CheckCircle,
                                                        iconColor = colors.success
                                                    )
                                                }
                                                cancelledStr?.let {
                                                    TimelineStampRow(
                                                        title = "Cancelled",
                                                        timestamp = it,
                                                        icon = Icons.Default.Cancel,
                                                        iconColor = colors.error
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Financial Dashboard matrix (replaces separate cards with integrated design)
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(spacing.xs)
                                    ) {
                                        Text(
                                            text = "FINANCIAL SUMMARY",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textMuted
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                                        ) {
                                            FinancialInfoItem(
                                                modifier = Modifier.weight(1f),
                                                title = "Budget/Income",
                                                value = totalIncome.formatToBDT(),
                                                color = colors.income,
                                                icon = Icons.Rounded.Paid
                                            )
                                            FinancialInfoItem(
                                                modifier = Modifier.weight(1f),
                                                title = "Expense",
                                                value = totalExpense.formatToBDT(),
                                                color = colors.expense,
                                                icon = Icons.Rounded.AttachMoney
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                                        ) {
                                            FinancialInfoItem(
                                                modifier = Modifier.weight(1f),
                                                title = "Remaining",
                                                value = p.remainingPayment.formatToBDT(),
                                                color = if (p.isFullyPaid) colors.success else colors.warning,
                                                icon = Icons.Rounded.Paid
                                            )
                                            FinancialInfoItem(
                                                modifier = Modifier.weight(1f),
                                                title = "Net Profit",
                                                value = profit.formatToBDT(),
                                                color = if (profit >= 0) colors.success else colors.error,
                                                icon = Icons.Rounded.Timeline
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                /**
                 * TRANSACTIONS
                 */
                if (transactions.isNotEmpty()) {

                    item {

                        Column(
                            modifier = Modifier.padding(horizontal = spacing.screenPadding),
                            verticalArrangement = Arrangement.spacedBy(spacing.md)
                        ) {

                            SectionHeader(
                                title = "Recent Transactions",
                                modifier = Modifier.padding(horizontal = spacing.xs)
                            )

                            Column(
                                verticalArrangement = Arrangement.spacedBy(spacing.xs)
                            ) {

                                transactions.sortedByDescending { it.date }.take(8).forEach { txn ->

                                    AppTransactionItem(
                                        category = if (txn.type == "Income") {
                                            "Payment"
                                        } else {
                                            txn.category.ifBlank {
                                                "Expense"
                                            }
                                        },
                                        amount = txn.amount.formatToBDT(),
                                        timestamp = txn.date,
                                        type = txn.type,
                                        note = txn.note.takeIf {
                                            it.isNotBlank()
                                        })
                                }
                            }
                        }
                    }
                }

                /**
                 * MILESTONES
                 */
                if (p.status != "Pending" && p.status != "Cancelled") {

                    item {

                        Column(
                            modifier = Modifier.padding(horizontal = spacing.screenPadding),
                            verticalArrangement = Arrangement.spacedBy(spacing.md)
                        ) {

                            SectionHeader(
                                title = "Milestones",
                                modifier = Modifier.padding(horizontal = spacing.xs)
                            )

                            if (steps.isEmpty()) {

                                EmptyMilestoneState()
                            } else {

                                val sortedSteps = remember(steps) {
                                    steps.distinctBy { it.id }.sortedBy { it.order }
                                }
                                
                                val firstIncompleteIndex = remember(sortedSteps) {
                                    sortedSteps.indexOfFirst { !it.isCompleted }.let { if (it == -1) sortedSteps.size else it }
                                }

                                Column(
                                    verticalArrangement = Arrangement.Top
                                ) {

                                    sortedSteps.forEachIndexed { index, step ->

                                        StepRow(
                                            step = step,
                                            isFirst = index == 0,
                                            isLast = index == sortedSteps.lastIndex,
                                            isClickable = p.status != "Completed" && (index == firstIncompleteIndex || index == firstIncompleteIndex - 1),
                                            onToggle = {
                                                onToggleStep(step)
                                            })
                                    }
                                }
                            }
                        }
                    }
                }

                /**
                 * CONFIRM ACTIONS
                 */
                if (p.status == "Pending") {

                    item {

                        Column(
                            modifier = Modifier.padding(horizontal = spacing.screenPadding),
                            verticalArrangement = Arrangement.spacedBy(spacing.md)
                        ) {

                            SectionHeader(
                                title = "Project Actions",
                                modifier = Modifier.padding(horizontal = spacing.xs)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.md)
                            ) {

                                AppButton(
                                    text = "Confirm Project",
                                    onClick = { onUpdateStatus("Confirmed") },
                                    modifier = Modifier.weight(1.5f),
                                    containerColor = colors.primary
                                )

                                AppOutlinedButton(
                                    text = "Cancel",
                                    onClick = { onUpdateStatus("Cancelled") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * MODALS
     */
    if (showExpenseModal) {

        AddProjectExpenseModal(wallets = wallets, onDismiss = {
            showExpenseModal = false
        }, onConfirm = { amount, category, walletId, note ->

            onAddExpense(
                amount, category, walletId, note
            )

            showExpenseModal = false
        })
    }

    if (showPaymentModal) {

        RecordPaymentModal(
            wallets = wallets,
            remaining = project?.remainingPayment ?: 0.0,
            onDismiss = {
                showPaymentModal = false
            },
            onConfirm = { amount, walletId, note ->

                onRecordPayment(
                    amount, walletId, note
                )

                showPaymentModal = false
            })
    }

    if (showEditSheet) {

        project?.let { p ->

            EditProjectSheet(project = p, onDismiss = {
                showEditSheet = false
            }, onStatusChange = {
                onUpdateStatus(it)
                showEditSheet = false
            }, onDelete = {
                onDeleteProject(onBack)
            })
        }
    }
}

@Composable
private fun ModernStatCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color
) {

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(NexTheme.radius.xl),
        tonalElevation = NexTheme.elevation.xs,
        color = colors.surface
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Surface(
                shape = CircleShape, color = color.copy(alpha = 0.12f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.padding(spacing.sm).size(24.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted
                )
            }
        }
    }
}

@Composable
private fun EmptyMilestoneState() {

    val colors = NexTheme.colors

    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = NexTheme.spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "No milestones added yet",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun WorkDetailsScreenPreview() {

    NexTrackTheme {

        WorkDetailsContent(
            project = WorkLog(
                id = 1,
                networkEntityId = 1,
                title = "Modern House Design",
                category = "Architecture",
                status = "In Progress",
                progress = 75,
                income = 100000.0,
                paidAmount = 60000.0,
                date = System.currentTimeMillis()
            ),
            client = NetworkEntity(
                id = 1,
                name = "John Doe",
                phone = "01700000000",
                relationshipType = "Client"
            ),
            steps = listOf(
                WorkLogStep(
                    id = 1, workLogId = 1, title = "Design UI", description = "Create Figma designs", isCompleted = true, order = 0
                ), WorkLogStep(
                    id = 2, workLogId = 1, title = "Develop App", description = "Implement features", isCompleted = false, order = 1
                )
            ),
            transactions = listOf(
                Transaction(
                    id = 1, walletId = 1, amount = 30000.0, type = "Income", date = System.currentTimeMillis(), category = "Payment"
                ), Transaction(
                    id = 2, walletId = 1, amount = 5000.0, type = "Expense", date = System.currentTimeMillis() - 86400000, category = "Hosting"
                )
            ),
            wallets = listOf(
                Wallet(
                    id = 1, name = "Cash", type = "Physical", balance = 50000.0
                )
            ),
            projectDues = emptyList(),
            onBack = {},
            onNavigateToEdit = {},
            onNavigateToFinish = {},
            onAddExpense = { _, _, _, _ -> },
            onRecordPayment = { _, _, _ -> },
            onToggleStep = {},
            onUpdateStatus = {},
            onDeleteProject = {}
        )
    }
}

@Composable
private fun TimelineStampRow(
    title: String,
    timestamp: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "$title:",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary
        )
        Text(
            text = timestamp,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun FinancialInfoItem(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(NexTheme.radius.md),
        color = colors.surfaceSecondary,
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Surface(
                shape = CircleShape,
                color = color.copy(alpha = 0.12f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

