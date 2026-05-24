package com.nazrul.nextrack.features.work.details

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.model.WorkLogStep
import com.nazrul.nextrack.core.ui.components.*
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.common.AddProjectExpenseModal
import com.nazrul.nextrack.features.dashboard.formatToBDT
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun statusColor(status: String, colors: NexColors): Color = when (status) {
    "Pending" -> colors.warning
    "Confirmed" -> colors.accent
    "In Progress" -> colors.primary
    "Completed" -> colors.success
    "Cancelled" -> colors.error
    else -> colors.textMuted
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailsScreen(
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

    var showExpenseModal by remember { mutableStateOf(false) }
    var showPaymentModal by remember { mutableStateOf(false) }
    var showAddStepDialog by remember { mutableStateOf(false) }
    var editingStep by remember { mutableStateOf<WorkLogStep?>(null) }
    var deletingStep by remember { mutableStateOf<WorkLogStep?>(null) }
    var showEditSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.showFinishModal.collect {
            viewModel.project.value?.let { p -> onNavigateToFinish?.invoke(p.id) }
        }
    }

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    // Derive start/end time from milestones
    val startTime = remember(steps) {
        steps.filter { it.isCompleted }
            .mapNotNull { it.completedAt }
            .minOrNull()
    }
    val endTime = remember(project, steps) {
        val p = project ?: return@remember null
        if (p.status == "Completed") {
            steps.filter { it.isCompleted }
                .mapNotNull { it.completedAt }
                .maxOrNull()
        } else null
    }

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = project?.title ?: "Project",
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary) } },
                actions = {
                    IconButton(onClick = { if (onNavigateToEdit != null) project?.let { onNavigateToEdit(it.id) } else showEditSheet = true }) { Icon(Icons.Default.Edit, null, tint = colors.textSecondary) }
                }
            )
        },
        bottomBar = {
            project?.let { p ->
                if (p.status == "Confirmed" || p.status == "In Progress") {
                    Surface(color = colors.surface.copy(alpha = 0.95f), tonalElevation = 8.dp) {
                        Row(Modifier.fillMaxWidth().padding(spacing.md).navigationBarsPadding(), horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            if (!p.isFullyPaid) {
                                AppOutlinedButton(text = "Payment", onClick = { showPaymentModal = true }, modifier = Modifier.weight(1f))
                            }
                            AppOutlinedButton(text = "Expense", onClick = { showExpenseModal = true }, modifier = Modifier.weight(1f))
                            if ((p.progress >= 100 || steps.isEmpty()) && p.status != "Completed") {
                                AppButton(text = "Finish", onClick = { onNavigateToFinish?.invoke(p.id) }, modifier = Modifier.weight(1f), containerColor = colors.success)
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        project?.let { p ->
            val sColor = statusColor(p.status, colors)

            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = spacing.lg, vertical = spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                // ─── Header: Status + Category + Client ─────────────
                item(key = "header") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        AppChip(label = p.status, selected = true, onClick = {}, selectedColor = sColor)
                        Text(p.category, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        client?.let { c ->
                            Text("• ${c.name}", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                        }
                    }
                }

                // ─── Timeline Card (Start / End Time) ───────────────
                if (startTime != null || endTime != null) {
                    item(key = "timeline") {
                        val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault()) }
                        AppCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("Started", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = startTime?.let { dateFormat.format(Date(it)) } ?: "—",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        if (p.status == "Completed") "Finished" else "In Progress",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = endTime?.let { dateFormat.format(Date(it)) } ?: "—",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = if (endTime != null) colors.success else colors.textSecondary
                                    )
                                }
                            }
                            // Duration
                            if (startTime != null && endTime != null) {
                                Spacer(Modifier.height(spacing.sm))
                                val durationDays = ((endTime - startTime) / 86400000L).toInt()
                                val durationText = when {
                                    durationDays == 0 -> "Same day"
                                    durationDays == 1 -> "1 day"
                                    else -> "$durationDays days"
                                }
                                Text("Duration: $durationText", style = MaterialTheme.typography.labelSmall, color = colors.accent, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }

                // ─── Financials ─────────────────────────────────────
                item(key = "financials") {
                    val totalExpenseVal = remember(transactions) { transactions.filter { it.type == "Expense" }.sumOf { it.amount } }
                    val totalReceivedVal = remember(transactions) { transactions.filter { it.type == "Income" }.sumOf { it.amount } }
                    val totalRemainingDueVal = remember(projectDues) { projectDues.sumOf { it.remainingAmount } }
                    val netProfitVal = remember(totalReceivedVal, totalExpenseVal) { totalReceivedVal - totalExpenseVal }

                    AppCard {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                            Text("Financial Summary", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)

                            // Budget - full width hero
                            Surface(
                                color = colors.primary.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(Modifier.fillMaxWidth().padding(spacing.md), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Total Income", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                                    Spacer(Modifier.height(4.dp))
                                    Text(totalReceivedVal.formatToBDT(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = colors.success)
                                }
                            }

                            // 2x2 grid
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                                FinStatCard("Paid", p.paidAmount.formatToBDT(), colors.success, Modifier.weight(1f))
                                FinStatCard("Expense", totalExpenseVal.formatToBDT(), colors.error, Modifier.weight(1f))
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                                if (totalRemainingDueVal > 0) {
                                    FinStatCard("Due", totalRemainingDueVal.formatToBDT(), colors.warning, Modifier.weight(1f))
                                }
                                FinStatCard("Profit", netProfitVal.formatToBDT(), if (netProfitVal >= 0) colors.success else colors.error, Modifier.weight(1f))
                            }

                            // Progress
                            if (p.progress > 0) {
                                HorizontalDivider(color = colors.divider.copy(alpha = 0.5f))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Progress", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                                    Text("${p.progress}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = sColor)
                                }
                                LinearProgressIndicator(progress = { p.progress / 100f }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape), color = sColor, trackColor = colors.divider)
                            }
                        }
                    }
                }

                // ─── Transactions ───────────────────────────────────
                val payments = transactions.filter { it.type == "Income" }
                val expenses = transactions.filter { it.type == "Expense" }
                if (payments.isNotEmpty() || expenses.isNotEmpty()) {
                    item(key = "transactions") {
                        AppCard {
                            Text("Transactions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                            Spacer(Modifier.height(spacing.sm))
                            (payments + expenses).sortedByDescending { it.date }.take(10).forEach { txn ->
                                AppTransactionItem(
                                    category = if (txn.type == "Income") "Payment" else txn.category.ifBlank { "Expense" },
                                    amount = txn.amount.formatToBDT(),
                                    timestamp = txn.date,
                                    type = txn.type,
                                    note = txn.note.takeIf { it.isNotBlank() }
                                )
                                Spacer(Modifier.height(spacing.sm))
                            }
                        }
                    }
                }

                // ─── Confirm / Cancel Actions ───────────────────────
                if (p.status == "Pending") {
                    item(key = "confirm_actions") {
                        AppCard {
                            Text("Awaiting Confirmation", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            Spacer(Modifier.height(spacing.sm))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                                AppButton(text = "Confirm", onClick = { viewModel.updateStatus("Confirmed") }, modifier = Modifier.weight(1f), containerColor = colors.success)
                                AppButton(text = "Cancel", onClick = { viewModel.updateStatus("Cancelled") }, modifier = Modifier.weight(1f), containerColor = colors.error)
                            }
                        }
                    }
                }

                // ─── Client Card ────────────────────────────────────
                client?.let { c ->
                    if (!c.phone.isNullOrBlank()) {
                        item(key = "client") {
                            AppCard {
                                ClientContactRow(c)
                            }
                        }
                    }
                }

                // ─── Milestones ─────────────────────────────────────
                if (p.status != "Pending" && p.status != "Cancelled") {
                    item(key = "milestones") {
                        AppCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Milestones", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                if (p.status == "Confirmed" || p.status == "In Progress") {
                                    IconButton(onClick = { showAddStepDialog = true }, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.Add, null, tint = colors.primary, modifier = Modifier.size(18.dp)) }
                                }
                            }
                            Spacer(Modifier.height(spacing.sm))
                            if (steps.isNotEmpty()) {
                                val sortedSteps = steps.distinctBy { it.id }.sortedBy { it.order }
                                val firstUnchecked = sortedSteps.indexOfFirst { !it.isCompleted }
                                sortedSteps.forEachIndexed { idx, step ->
                                    val canToggle = idx == firstUnchecked || (step.isCompleted && idx == firstUnchecked - 1)
                                    StepRow(
                                        step = step,
                                        isLast = idx == sortedSteps.lastIndex,
                                        enabled = canToggle,
                                        onToggle = { if (canToggle) viewModel.toggleStep(step) },
                                        onEdit = { editingStep = step },
                                        onDelete = { deletingStep = step }
                                    )
                                }
                            } else {
                                Text("No milestones defined", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                            }
                        }
                    }
                }

                // ─── Linked Dues ────────────────────────────────────
                if (projectDues.isNotEmpty()) {
                    item(key = "dues") {
                        AppCard {
                            Text("Linked Dues", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                            Spacer(Modifier.height(spacing.md))
                            val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }
                            projectDues.forEach { due ->
                                Column(Modifier.fillMaxWidth()) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column {
                                            Text("Project Due", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(due.remainingAmount.formatToBDT(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (due.isCompleted) colors.success else colors.warning)
                                                if (due.totalAmount > due.remainingAmount) {
                                                    Text("of ${due.totalAmount.formatToBDT()}", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                                }
                                            }
                                        }
                                        if (due.isCompleted) {
                                            Icon(Icons.Default.CheckCircle, null, tint = colors.success, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    if (due.paymentHistory.isNotEmpty()) {
                                        Spacer(Modifier.height(spacing.sm))
                                        Text("Payment History", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = colors.textSecondary)
                                        due.paymentHistory.sortedByDescending { it.paidAt }.forEach { payment ->
                                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(dateFormatter.format(Date(payment.paidAt)), style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                                                Text(payment.amount.formatToBDT(), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = colors.success)
                                            }
                                        }
                                    }
                                    if (!due.isCompleted) {
                                        Spacer(Modifier.height(spacing.md))
                                        Text("Manage this due in the Dues section to record payments.", style = MaterialTheme.typography.labelSmall, color = colors.textMuted, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                                    }
                                    if (due != projectDues.last()) {
                                        HorizontalDivider(Modifier.padding(vertical = spacing.md), color = colors.divider.copy(alpha = 0.5f))
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "bottom_spacer") { Spacer(Modifier.height(80.dp)) }
            }
        }
    }

    // Dialogs
    if (showExpenseModal) { AddProjectExpenseModal(wallets = wallets, onDismiss = { showExpenseModal = false }, onConfirm = { a, c, w, n -> viewModel.addExpense(a, c, w, n); showExpenseModal = false }) }
    if (showPaymentModal) { RecordPaymentModal(wallets = wallets, remaining = project?.remainingPayment ?: 0.0, onDismiss = { showPaymentModal = false }, onConfirm = { a, w, n -> viewModel.recordPayment(a, w, n); showPaymentModal = false }) }
    if (showAddStepDialog) { StepDialog(title = "Add Milestone", onDismiss = { showAddStepDialog = false }, onConfirm = { t, d -> viewModel.addStep(t, d); showAddStepDialog = false }) }
    editingStep?.let { s -> StepDialog(title = "Edit Milestone", initialTitle = s.title, initialDescription = s.description, onDismiss = { editingStep = null }, onConfirm = { t, d -> viewModel.editStep(s, t, d); editingStep = null }) }
    deletingStep?.let { s -> AlertDialog(onDismissRequest = { deletingStep = null }, containerColor = colors.surfaceVariant, title = { Text("Delete?", color = colors.textPrimary) }, text = { Text("Remove \"${s.title}\"?", color = colors.textSecondary) }, confirmButton = { TextButton(onClick = { viewModel.deleteStep(s); deletingStep = null }) { Text("Delete", color = colors.error) } }, dismissButton = { TextButton(onClick = { deletingStep = null }) { Text("Cancel", color = colors.textSecondary) } }) }
    if (showEditSheet) { project?.let { p -> EditProjectSheet(p, onDismiss = { showEditSheet = false }, onStatusChange = { viewModel.updateStatus(it); showEditSheet = false }, onDelete = { viewModel.deleteProject(onSuccess = onBack) }) } }
}

@Composable
private fun FinStatCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.08f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = NexTheme.colors.textMuted)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
        }
    }
}

@Composable
private fun ClientContactRow(client: NetworkEntity, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val colors = NexTheme.colors
    AppListItem(
        headline = client.name,
        supportingText = client.phone,
        modifier = modifier,
        trailingContent = {
            IconButton(onClick = { client.phone?.let { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$it"))) } }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Call, null, tint = colors.success, modifier = Modifier.size(16.dp))
            }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StepRow(step: WorkLogStep, isLast: Boolean, enabled: Boolean, onToggle: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val tint = if (step.isCompleted) colors.success else if (enabled) colors.textMuted else colors.border
    var showMenu by remember { mutableStateOf(false) }

    Row(Modifier.fillMaxWidth().combinedClickable(onClick = { if (enabled) onToggle() }, onLongClick = { showMenu = true }).padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(24.dp)) {
            Icon(if (step.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null, tint = tint, modifier = Modifier.size(20.dp))
            if (!isLast) Box(Modifier.width(1.5.dp).height(28.dp).background(tint.copy(alpha = 0.2f)))
        }
        Spacer(Modifier.width(spacing.sm))
        Column(Modifier.weight(1f).padding(bottom = spacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(step.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = if (step.isCompleted) colors.textPrimary else colors.textSecondary, modifier = Modifier.weight(1f))
                if (step.isCompleted && step.completedAt != null) {
                    Text(text = com.nazrul.nextrack.core.ui.util.formatDateTime(step.completedAt!!), style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                }
            }
            if (step.description.isNotBlank()) Text(step.description, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
        }
        Box { DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) { DropdownMenuItem(text = { Text("Edit") }, onClick = { showMenu = false; onEdit() }); DropdownMenuItem(text = { Text("Delete", color = colors.error) }, onClick = { showMenu = false; onDelete() }) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProjectSheet(project: WorkLog, onDismiss: () -> Unit, onStatusChange: (String) -> Unit, onDelete: () -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    var showDeleteConfirm by remember { mutableStateOf(false) }
    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(spacing.xxl).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            Text("Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            if (project.status == "Pending") {
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    AppButton(text = "Confirm", onClick = { onStatusChange("Confirmed") }, modifier = Modifier.weight(1f), containerColor = colors.success)
                    AppButton(text = "Cancel", onClick = { onStatusChange("Cancelled") }, modifier = Modifier.weight(1f), containerColor = colors.error)
                }
            }
            AppOutlinedButton(text = "Delete Project", onClick = { showDeleteConfirm = true }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(spacing.lg))
        }
    }
    if (showDeleteConfirm) {
        AlertDialog(onDismissRequest = { showDeleteConfirm = false }, containerColor = colors.surfaceVariant, title = { Text("Delete?", color = colors.textPrimary) }, text = { Text("Permanently remove this project?", color = colors.textSecondary) },
            confirmButton = { TextButton(onClick = { showDeleteConfirm = false; onDismiss(); onDelete() }) { Text("Delete", color = colors.error) } },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel", color = colors.textSecondary) } })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordPaymentModal(wallets: List<com.nazrul.nextrack.core.domain.model.Wallet>, remaining: Double, onDismiss: () -> Unit, onConfirm: (Double, Long, String) -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedWalletId by remember { mutableStateOf(wallets.firstOrNull()?.id ?: 0L) }
    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(spacing.xxl).navigationBarsPadding().imePadding(), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            Text("Record Payment", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            if (remaining > 0) Text("Remaining: ${remaining.formatToBDT()}", style = MaterialTheme.typography.labelSmall, color = colors.warning)
            AppTextField(value = amount, onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) amount = it }, label = "Amount", modifier = Modifier.fillMaxWidth())
            AppTextField(value = note, onValueChange = { note = it }, label = "Note", modifier = Modifier.fillMaxWidth())
            if (wallets.size > 1) { Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) { wallets.take(4).forEach { w -> FilterChip(selected = selectedWalletId == w.id, onClick = { selectedWalletId = w.id }, label = { Text(w.name, style = MaterialTheme.typography.labelSmall) }) } } }
            AppButton(text = "Record", onClick = { amount.toDoubleOrNull()?.let { onConfirm(it, selectedWalletId, note) } }, modifier = Modifier.fillMaxWidth(), enabled = (amount.toDoubleOrNull() ?: 0.0) > 0)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StepDialog(title: String, initialTitle: String = "", initialDescription: String = "", onDismiss: () -> Unit, onConfirm: (String, String) -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    var stepTitle by remember { mutableStateOf(initialTitle) }
    var stepDesc by remember { mutableStateOf(initialDescription) }
    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(spacing.xxl).navigationBarsPadding().imePadding(), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            AppTextField(value = stepTitle, onValueChange = { stepTitle = it }, label = "Title", modifier = Modifier.fillMaxWidth())
            AppTextField(value = stepDesc, onValueChange = { stepDesc = it }, label = "Description", modifier = Modifier.fillMaxWidth())
            AppButton(text = "Save", onClick = { if (stepTitle.isNotBlank()) onConfirm(stepTitle, stepDesc) }, enabled = stepTitle.isNotBlank(), modifier = Modifier.fillMaxWidth())
        }
    }
}
