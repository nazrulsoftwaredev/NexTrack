package com.nazrul.nextrack.features.work.details

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.model.WorkLogStep
import com.nazrul.nextrack.core.ui.components.AppBottomSheet
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.common.AddProjectExpenseModal
import com.nazrul.nextrack.features.common.CloseProjectModal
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
    viewModel: ProjectDetailsViewModel = hiltViewModel()
) {
    val project by viewModel.project.collectAsStateWithLifecycle()
    val client by viewModel.client.collectAsStateWithLifecycle()
    val steps by viewModel.steps.collectAsStateWithLifecycle()
    val transactions by viewModel.projectTransactions.collectAsStateWithLifecycle()
    val wallets by viewModel.wallets.collectAsStateWithLifecycle()
    val projectDues by viewModel.projectDues.collectAsStateWithLifecycle()

    var showExpenseModal by remember { mutableStateOf(false) }
    var showCloseModal by remember { mutableStateOf(false) }
    var showPaymentModal by remember { mutableStateOf(false) }
    var showAddStepDialog by remember { mutableStateOf(false) }
    var editingStep by remember { mutableStateOf<WorkLogStep?>(null) }
    var deletingStep by remember { mutableStateOf<WorkLogStep?>(null) }
    var showEditSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.showFinishModal.collect { showCloseModal = true } }

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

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
                                OutlinedButton(onClick = { showPaymentModal = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp)) {
                                    Text("Payment", style = MaterialTheme.typography.labelSmall, color = colors.success)
                                }
                            }
                            OutlinedButton(onClick = { showExpenseModal = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp)) {
                                Text("Expense", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                            }
                            if ((p.progress >= 100 || steps.isEmpty()) && p.status != "Completed") {
                                Button(onClick = { showCloseModal = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = colors.success)) {
                                    Text("Finish", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        project?.let { p ->
            val sColor = statusColor(p.status, colors)
            val totalExpense = transactions.filter { it.type == "Expense" }.sumOf { it.amount }
            val totalRemainingDue = projectDues.sumOf { it.remainingAmount }
            val totalDuePaid = projectDues.sumOf { it.paidAmount }
            val totalReceived = p.paidAmount + totalDuePaid
            val netProfit = totalReceived - totalExpense
            val radius = NexTheme.radius

            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = spacing.lg, vertical = spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                // ─── Status + Category + Client ─────────────────────
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        Surface(color = sColor.copy(alpha = 0.1f), shape = RoundedCornerShape(4.dp)) {
                            Text(p.status, modifier = Modifier.padding(horizontal = spacing.sm, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, color = sColor, fontWeight = FontWeight.Bold)
                        }
                        Text("•", color = colors.textMuted)
                        Text(p.category, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        client?.let { c ->
                            Text("•", color = colors.textMuted)
                            Text(c.name, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        }
                    }
                }

                // ─── Financials Card ────────────────────────────────
                item {
                    Surface(
                        shape = RoundedCornerShape(radius.lg),
                        color = colors.surface,
                    ) {
                        Column(Modifier.padding(spacing.lg)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                FinStat("Budget", p.income.formatToBDT(), colors.textPrimary)
                                FinStat("Received", totalReceived.formatToBDT(), colors.success)
                                if (totalRemainingDue > 0) {
                                    FinStat("Due", totalRemainingDue.formatToBDT(), colors.warning)
                                }
                                FinStat("Expense", totalExpense.formatToBDT(), colors.error)
                                FinStat("Profit", netProfit.formatToBDT(), if (netProfit >= 0) colors.success else colors.error)
                            }
                            if (p.progress > 0) {
                                Spacer(Modifier.height(spacing.md))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Progress", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                    Text("${p.progress}%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = sColor)
                                }
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(progress = { p.progress / 100f }, modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape), color = sColor, trackColor = colors.divider)
                            }
                        }
                    }
                }

                // ─── Payments Card ──────────────────────────────────
                val payments = transactions.filter { it.type == "Income" }
                val expenses = transactions.filter { it.type == "Expense" }
                if (payments.isNotEmpty() || expenses.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(radius.lg),
                            color = colors.surface,
                        ) {
                            Column(Modifier.padding(spacing.lg)) {
                                Text("Transactions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                Spacer(Modifier.height(spacing.sm))
                                (payments + expenses).sortedByDescending { it.date }.take(10).forEach { txn ->
                                    com.nazrul.nextrack.core.ui.components.AppTransactionItem(
                                        category = if (txn.type == "Income") "Payment" else txn.category.ifBlank { "Expense" },
                                        amount = txn.amount.formatToBDT(),
                                        timestamp = txn.date,
                                        type = txn.type,
                                        note = txn.note.takeIf { it.isNotBlank() }
                                    )
                                }
                            }
                        }
                    }
                }

                // ─── Confirm / Cancel Actions ───────────────────────
                if (p.status == "Pending") {
                    item {
                        Surface(
                            shape = RoundedCornerShape(radius.lg),
                            color = colors.surface,
                        ) {
                            Column(Modifier.padding(spacing.lg), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                                Text("Awaiting Confirmation", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                                    Button(
                                        onClick = { viewModel.updateStatus("Confirmed") },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.success)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(16.dp), tint = Color.White)
                                        Spacer(Modifier.width(spacing.xs))
                                        Text("Confirm", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.updateStatus("Cancelled") },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.error.copy(alpha = 0.5f))
                                    ) {
                                        Icon(Icons.Default.Cancel, null, modifier = Modifier.size(16.dp), tint = colors.error)
                                        Spacer(Modifier.width(spacing.xs))
                                        Text("Cancel", style = MaterialTheme.typography.labelSmall, color = colors.error)
                                    }
                                }
                            }
                        }
                    }
                }

                // ─── Client Card ────────────────────────────────────
                client?.let { c ->
                    if (!c.phone.isNullOrBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(radius.lg),
                                color = colors.surface,
                            ) {
                                ClientContactRow(c, Modifier.padding(horizontal = spacing.lg, vertical = spacing.md))
                            }
                        }
                    }
                }

                // ─── Milestones Card ────────────────────────────────
                if (p.status != "Pending" && p.status != "Cancelled") {
                    item {
                        Surface(
                            shape = RoundedCornerShape(radius.lg),
                            color = colors.surface,
                        ) {
                            Column(Modifier.padding(spacing.lg)) {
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
                }

                // ─── Linked Dues Card ───────────────────────────────
                if (projectDues.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(radius.lg),
                            color = colors.surface,
                        ) {
                            Column(Modifier.padding(spacing.lg)) {
                                Text("Linked Dues", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                Spacer(Modifier.height(spacing.md))
                                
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
                                            val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }
                                            due.paymentHistory.sortedByDescending { it.paidAt }.forEach { payment ->
                                                Row(
                                                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        dateFormatter.format(Date(payment.paidAt)),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = colors.textMuted
                                                    )
                                                    Text(
                                                        payment.amount.formatToBDT(),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Medium,
                                                        color = colors.success
                                                    )
                                                }
                                            }
                                        }
                                        
                                        if (!due.isCompleted) {
                                            Spacer(Modifier.height(spacing.md))
                                            Text(
                                                "Manage this due in the Dues section to record payments.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textMuted,
                                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                            )
                                        }
                                        
                                        if (due != projectDues.last()) {
                                            HorizontalDivider(Modifier.padding(vertical = spacing.md), color = colors.divider.copy(alpha = 0.5f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }

    // Dialogs
    if (showExpenseModal) { AddProjectExpenseModal(wallets = wallets, onDismiss = { showExpenseModal = false }, onConfirm = { a, c, w, n -> viewModel.addExpense(a, c, w, n); showExpenseModal = false }) }
    if (showCloseModal) { CloseProjectModal(wallets = wallets, onDismiss = { showCloseModal = false }, onConfirm = { f, w, markDue, _ -> viewModel.finishProject(f, w, markDue); showCloseModal = false }) }
    if (showPaymentModal) { RecordPaymentModal(wallets = wallets, remaining = project?.remainingPayment ?: 0.0, onDismiss = { showPaymentModal = false }, onConfirm = { a, w, n -> viewModel.recordPayment(a, w, n); showPaymentModal = false }) }
    if (showAddStepDialog) { StepDialog(title = "Add Milestone", onDismiss = { showAddStepDialog = false }, onConfirm = { t, d -> viewModel.addStep(t, d); showAddStepDialog = false }) }
    editingStep?.let { s -> StepDialog(title = "Edit Milestone", initialTitle = s.title, initialDescription = s.description, onDismiss = { editingStep = null }, onConfirm = { t, d -> viewModel.editStep(s, t, d); editingStep = null }) }
    deletingStep?.let { s -> AlertDialog(onDismissRequest = { deletingStep = null }, containerColor = colors.surfaceVariant, title = { Text("Delete?", color = colors.textPrimary) }, text = { Text("Remove \"${s.title}\"?", color = colors.textSecondary) }, confirmButton = { TextButton(onClick = { viewModel.deleteStep(s); deletingStep = null }) { Text("Delete", color = colors.error) } }, dismissButton = { TextButton(onClick = { deletingStep = null }) { Text("Cancel", color = colors.textSecondary) } }) }
    if (showEditSheet) { project?.let { p -> EditProjectSheet(p, onDismiss = { showEditSheet = false }, onStatusChange = { viewModel.updateStatus(it); showEditSheet = false }, onDelete = { viewModel.deleteProject(onSuccess = onBack) }) } }
}

@Composable
private fun FinStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelSmall, color = NexTheme.colors.textMuted)
    }
}

@Composable
private fun ClientContactRow(client: NetworkEntity, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(client.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = colors.textPrimary)
            Text(client.phone ?: "", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
        }
        IconButton(onClick = { client.phone?.let { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$it"))) } }, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.Call, null, tint = colors.success, modifier = Modifier.size(16.dp))
        }
    }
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
                Text(
                    step.title,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = if (step.isCompleted) colors.textPrimary else colors.textSecondary,
                    modifier = Modifier.weight(1f)
                )
                val completedAt = step.completedAt
                if (step.isCompleted && completedAt != null) {
                    Text(
                        text = com.nazrul.nextrack.core.ui.util.formatDateTime(completedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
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
                    OutlinedButton(onClick = { onStatusChange("Confirmed") }, modifier = Modifier.weight(1f)) { Text("Confirm", color = colors.success, style = MaterialTheme.typography.labelSmall) }
                    OutlinedButton(onClick = { onStatusChange("Cancelled") }, modifier = Modifier.weight(1f)) { Text("Cancel", color = colors.error, style = MaterialTheme.typography.labelSmall) }
                }
            }
            OutlinedButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error)) {
                Text("Delete Project", style = MaterialTheme.typography.labelSmall)
            }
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
