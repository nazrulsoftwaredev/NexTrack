package com.nazrul.nextrack.features.work.details

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.model.WorkLogStep
import com.nazrul.nextrack.core.domain.model.Due
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.common.AddProjectExpenseModal
import com.nazrul.nextrack.features.common.CloseProjectModal
import com.nazrul.nextrack.features.dashboard.formatToBDT
import java.text.SimpleDateFormat
import java.util.*

private fun statusColor(status: String): Color = when (status) {
    "Pending" -> Color(0xFFFFA500)
    "Confirmed" -> Color(0xFF4ECDC4)
    "In Progress" -> Color(0xFF6C9FFF)
    "Completed" -> Color(0xFF4CAF50)
    "Cancelled" -> Color(0xFFE53935)
    else -> Color(0xFF9E9E9E)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailsScreen(
    onBack: () -> Unit,
    onNavigateToEdit: ((Long) -> Unit)? = null,
    viewModel: ProjectDetailsViewModel = hiltViewModel()
) {
    val project by viewModel.project.collectAsState()
    val client by viewModel.client.collectAsState()
    val steps by viewModel.steps.collectAsState()
    val transactions by viewModel.projectTransactions.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    val projectDues by viewModel.projectDues.collectAsState()

    var showExpenseModal by remember { mutableStateOf(false) }
    var showCloseModal by remember { mutableStateOf(false) }
    var showPaymentModal by remember { mutableStateOf(false) }
    var showAddStepDialog by remember { mutableStateOf(false) }
    var editingStep by remember { mutableStateOf<WorkLogStep?>(null) }
    var deletingStep by remember { mutableStateOf<WorkLogStep?>(null) }
    var showEditSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.showFinishModal.collect { showCloseModal = true } }

    val colors = NexTheme.colors

    Scaffold(
        containerColor = colors.background,
        topBar = {
            AppTopBar(
                title = "Project Tracker",
                subtitle = project?.category ?: "Details",
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Neutral200) } },
                actions = {
                    IconButton(onClick = { if (onNavigateToEdit != null) project?.let { onNavigateToEdit(it.id) } else showEditSheet = true }) { Icon(Icons.Default.Edit, null, tint = Neutral300) }
                    IconButton(onClick = { showEditSheet = true }) { Icon(Icons.Default.MoreVert, null, tint = Neutral300) }
                }
            )
        },
        bottomBar = {
            project?.let { p ->
                if (p.status == "Confirmed" || p.status == "In Progress") {
                    Surface(color = colors.surface.copy(alpha = 0.95f), tonalElevation = 8.dp, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))) {
                        Row(Modifier.fillMaxWidth().padding(16.dp).navigationBarsPadding(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!p.isFullyPaid) {
                                OutlinedButton(onClick = { showPaymentModal = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Success400.copy(alpha = 0.3f))) {
                                    Icon(Icons.Default.Payments, null, modifier = Modifier.size(16.dp), tint = Success400); Spacer(Modifier.width(4.dp)); Text("Payment", color = Success400, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            OutlinedButton(onClick = { showExpenseModal = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Primary400.copy(alpha = 0.3f))) {
                                Icon(Icons.AutoMirrored.Filled.ReceiptLong, null, modifier = Modifier.size(16.dp), tint = Primary400); Spacer(Modifier.width(4.dp)); Text("Expense", color = Primary400, style = MaterialTheme.typography.labelMedium)
                            }
                            if ((p.progress >= 100 || steps.isEmpty()) && p.status != "Completed") {
                                Button(onClick = { showCloseModal = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Success400)) {
                                    Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(16.dp), tint = Color.Black); Spacer(Modifier.width(4.dp)); Text("Finish", fontWeight = FontWeight.Bold, color = Color.Black, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        project?.let { p ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    item { ProjectHeaderCard(p) }
                    item { ClientCard(client) }
                    item { FinancialCard(p, transactions, projectDues) }

                    // Milestones section
                    if (p.status == "Pending" || p.status == "Cancelled") {
                        item { PendingCard(p.status) }
                    } else {
                        item {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Project Milestones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Neutral100)
                                if (p.status == "Confirmed" || p.status == "In Progress") {
                                    IconButton(onClick = { showAddStepDialog = true }) { Icon(Icons.Default.AddCircleOutline, null, tint = colors.primary) }
                                }
                            }
                        }
                        if (steps.isNotEmpty()) {
                            items(steps, key = { it.id }) { step ->
                                val sortedSteps = steps.sortedBy { it.order }
                                val firstUncheckedIndex = sortedSteps.indexOfFirst { !it.isCompleted }
                                val stepIndex = sortedSteps.indexOf(step)
                                val canToggle = stepIndex == firstUncheckedIndex || (step.isCompleted && stepIndex == firstUncheckedIndex - 1)
                                WorkflowStepItem(step, step == steps.last(), enabled = canToggle, onToggle = { if (canToggle) viewModel.toggleStep(step) }, onEdit = { editingStep = step }, onDelete = { deletingStep = step })
                            }
                        } else {
                            item { EmptyWorkflowState() }
                        }
                    }

                    // Linked Dues
                    if (projectDues.isNotEmpty()) {
                        item { Text("Linked Dues", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Neutral100) }
                        items(projectDues, key = { it.id }) { due ->
                            Surface(shape = RoundedCornerShape(NexTheme.radius.lg), color = Warning400.copy(alpha = 0.05f), border = BorderStroke(1.dp, Warning400.copy(alpha = 0.1f)), modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Flag, null, tint = Warning400, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("Receivable", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Neutral200)
                                        Text("Due: ${due.remainingAmount.formatToBDT()}", style = MaterialTheme.typography.labelSmall, color = Neutral400)
                                    }
                                    Text(due.totalAmount.formatToBDT(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Warning400)
                                }
                            }
                        }
                    }

                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }

    // Dialogs
    if (showExpenseModal) { AddProjectExpenseModal(wallets = wallets, onDismiss = { showExpenseModal = false }, onConfirm = { a, c, w, n -> viewModel.addExpense(a, c, w, n); showExpenseModal = false }) }
    if (showCloseModal) { CloseProjectModal(wallets = wallets, onDismiss = { showCloseModal = false }, onConfirm = { f, w, markDue, _ -> viewModel.finishProject(f, w, markDue); showCloseModal = false }) }
    if (showPaymentModal) { RecordPaymentModal(wallets = wallets, remaining = project?.remainingPayment ?: 0.0, onDismiss = { showPaymentModal = false }, onConfirm = { a, w, n -> viewModel.recordPayment(a, w, n); showPaymentModal = false }) }
    if (showAddStepDialog) { StepDialog(title = "Add Milestone", onDismiss = { showAddStepDialog = false }, onConfirm = { t, d -> viewModel.addStep(t, d); showAddStepDialog = false }) }
    editingStep?.let { s -> StepDialog(title = "Edit Milestone", initialTitle = s.title, initialDescription = s.description, onDismiss = { editingStep = null }, onConfirm = { t, d -> viewModel.editStep(s, t, d); editingStep = null }) }
    deletingStep?.let { s -> AlertDialog(onDismissRequest = { deletingStep = null }, containerColor = Neutral850, title = { Text("Delete Milestone?", color = Neutral100) }, text = { Text("Remove \"${s.title}\"?", color = Neutral300) }, confirmButton = { TextButton(onClick = { viewModel.deleteStep(s); deletingStep = null }) { Text("Delete", color = Error500) } }, dismissButton = { TextButton(onClick = { deletingStep = null }) { Text("Cancel", color = Neutral400) } }) }
    if (showEditSheet) { project?.let { p -> EditProjectSheet(p, onDismiss = { showEditSheet = false }, onStatusChange = { viewModel.updateStatus(it); showEditSheet = false }, onDelete = { viewModel.deleteProject(onSuccess = onBack) }) } }
}

@Composable
private fun ProjectHeaderCard(project: WorkLog) {
    val sColor = statusColor(project.status)
    Surface(shape = RoundedCornerShape(NexTheme.radius.xl), color = Neutral850.copy(alpha = 0.6f), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(project.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = Neutral100)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(project.category, style = MaterialTheme.typography.labelMedium, color = NexTheme.colors.primary)
                        Surface(color = sColor.copy(alpha = 0.12f), shape = RoundedCornerShape(6.dp)) {
                            Text(project.status, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall, color = sColor, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Surface(color = Success400.copy(alpha = 0.1f), shape = RoundedCornerShape(8.dp)) {
                    Text("৳${project.income.toInt()}", modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), color = Success400, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                }
            }
            Spacer(Modifier.height(24.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Completion Progress", style = MaterialTheme.typography.labelSmall, color = Neutral400)
                Text("${project.progress}%", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = sColor)
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(progress = { project.progress / 100f }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = sColor, trackColor = Color.White.copy(alpha = 0.08f))
        }
    }
}

@Composable
private fun ClientCard(client: NetworkEntity?) {
    val context = LocalContext.current
    Surface(shape = RoundedCornerShape(NexTheme.radius.lg), color = Color.White.copy(alpha = 0.06f), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(NexTheme.colors.primary.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Person, null, tint = NexTheme.colors.primary)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(client?.name ?: "Unknown Client", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = Neutral100)
                Text(client?.phone ?: "No phone number", style = MaterialTheme.typography.labelSmall, color = Neutral400)
            }
            IconButton(onClick = {
                client?.phone?.takeIf { it.isNotBlank() }?.let { phone ->
                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                }
            }, enabled = !client?.phone.isNullOrBlank()) { Icon(Icons.Default.Call, null, tint = if (!client?.phone.isNullOrBlank()) Success400 else Neutral600, modifier = Modifier.size(20.dp)) }
            IconButton(onClick = {
                client?.phone?.takeIf { it.isNotBlank() }?.let { phone ->
                    context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phone")))
                }
            }, enabled = !client?.phone.isNullOrBlank()) { Icon(Icons.AutoMirrored.Filled.Chat, null, tint = if (!client?.phone.isNullOrBlank()) Primary400 else Neutral600, modifier = Modifier.size(20.dp)) }
        }
    }
}

@Composable
private fun FinancialCard(project: WorkLog, transactions: List<com.nazrul.nextrack.core.domain.model.Transaction>, dues: List<Due> = emptyList()) {
    val expenses = transactions.filter { it.type == "Expense" }
    val payments = transactions.filter { it.type == "Income" }
    val totalExpense = expenses.sumOf { it.amount }
    val duePaidAmount = dues.sumOf { it.paidAmount }
    val dueTotal = dues.sumOf { it.totalAmount }
    val totalReceived = project.paidAmount + duePaidAmount
    val totalRemaining = project.income - totalReceived
    val paymentProgress = if (project.income > 0) (totalReceived / project.income).toFloat().coerceIn(0f, 1f) else 0f
    val isFullyPaid = project.income > 0 && totalReceived >= project.income
    val netProfit = totalReceived - totalExpense

    Surface(shape = RoundedCornerShape(NexTheme.radius.xl), color = Neutral850.copy(alpha = 0.4f), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text("Financial Summary", style = MaterialTheme.typography.labelMedium, color = Neutral400)
            Spacer(Modifier.height(12.dp))

            // Net Profit
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Net Profit", style = MaterialTheme.typography.labelSmall, color = Neutral500)
                    Text(netProfit.formatToBDT(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = if (netProfit >= 0) Success400 else Error400)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Budget", style = MaterialTheme.typography.labelSmall, color = Neutral500)
                    Text(project.income.formatToBDT(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Neutral200)
                }
            }

            // Payment progress
            if (project.income > 0) {
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Payment", style = MaterialTheme.typography.labelSmall, color = Neutral500)
                    Text("${(paymentProgress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (isFullyPaid) Success400 else Warning400)
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(progress = { paymentProgress }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape), color = if (isFullyPaid) Success400 else Warning400, trackColor = Color.White.copy(alpha = 0.08f))
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            Spacer(Modifier.height(12.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column { Text("Received", style = MaterialTheme.typography.labelSmall, color = Neutral500); Text(totalReceived.formatToBDT(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = Success400) }
                Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("Remaining", style = MaterialTheme.typography.labelSmall, color = Neutral500); Text(totalRemaining.coerceAtLeast(0.0).formatToBDT(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = Warning400) }
                Column(horizontalAlignment = Alignment.End) { Text("Expenses", style = MaterialTheme.typography.labelSmall, color = Neutral500); Text(totalExpense.formatToBDT(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = Error400) }
            }

            if (payments.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(Modifier.height(12.dp))
                payments.take(4).forEach { txn ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(txn.date)), style = MaterialTheme.typography.labelSmall, color = Neutral400)
                        Text(txn.amount.formatToBDT(), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = Success400)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WorkflowStepItem(step: WorkLogStep, isLast: Boolean, enabled: Boolean = true, onToggle: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val tint = if (step.isCompleted) Success400 else if (enabled) Neutral600 else Neutral700
    var showMenu by remember { mutableStateOf(false) }

    Row(Modifier.fillMaxWidth().combinedClickable(onClick = { if (enabled) onToggle() }, onLongClick = { showMenu = true }).padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(32.dp)) {
            Icon(if (step.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null, tint = tint, modifier = Modifier.size(24.dp))
            if (!isLast) { Box(Modifier.width(2.dp).height(48.dp).background(tint.copy(alpha = 0.2f))) }
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f).padding(bottom = 24.dp)) {
            Text(step.title, style = MaterialTheme.typography.bodyLarge, fontWeight = if (step.isCompleted) FontWeight.Medium else FontWeight.Normal, color = if (step.isCompleted) Neutral100 else Neutral400)
            if (step.description.isNotBlank()) { Text(step.description, style = MaterialTheme.typography.labelSmall, color = Neutral500) }
            if (step.isCompleted && step.completedAt != null) {
                Text("Completed on ${SimpleDateFormat("MMM dd, h:mm a", Locale.getDefault()).format(Date(step.completedAt!!))}", style = MaterialTheme.typography.labelSmall, color = Success400.copy(alpha = 0.7f), modifier = Modifier.padding(top = 4.dp))
            }
        }
        Box {
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(text = { Text("Edit") }, onClick = { showMenu = false; onEdit() }, leadingIcon = { Icon(Icons.Default.Edit, null) })
                DropdownMenuItem(text = { Text("Delete", color = Error400) }, onClick = { showMenu = false; onDelete() }, leadingIcon = { Icon(Icons.Default.Delete, null, tint = Error400) })
            }
        }
    }
}

@Composable
private fun PendingCard(status: String) {
    Surface(shape = RoundedCornerShape(NexTheme.radius.lg), color = Color.White.copy(alpha = 0.06f), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.HourglassEmpty, null, modifier = Modifier.size(48.dp), tint = Warning400.copy(alpha = 0.6f))
            Spacer(Modifier.height(16.dp))
            Text(if (status == "Pending") "Confirm this project to start tracking milestones" else "This project has been cancelled", color = Neutral400, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun EmptyWorkflowState() {
    Surface(shape = RoundedCornerShape(NexTheme.radius.lg), color = Color.White.copy(alpha = 0.06f), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Route, null, modifier = Modifier.size(48.dp), tint = Neutral700)
            Spacer(Modifier.height(16.dp))
            Text("No milestones defined", color = Neutral400, style = MaterialTheme.typography.bodyMedium)
            Text("Set up a workflow for this category in settings", color = Neutral500, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProjectSheet(project: WorkLog, onDismiss: () -> Unit, onStatusChange: (String) -> Unit, onDelete: () -> Unit) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Neutral850) {
        Column(Modifier.padding(24.dp).navigationBarsPadding()) {
            Text("Project Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Neutral100)
            Spacer(Modifier.height(20.dp))
            if (project.status == "Pending") {
                Text("Set Status", style = MaterialTheme.typography.labelMedium, color = Neutral400)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(onClick = { onStatusChange("Confirmed") }, shape = RoundedCornerShape(12.dp), color = Color(0xFF4ECDC4).copy(alpha = 0.1f), border = BorderStroke(1.dp, Color(0xFF4ECDC4).copy(alpha = 0.2f)), modifier = Modifier.weight(1f)) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) { Icon(Icons.Default.ThumbUp, null, tint = Color(0xFF4ECDC4), modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Confirm", color = Color(0xFF4ECDC4), fontWeight = FontWeight.Bold) }
                    }
                    Surface(onClick = { onStatusChange("Cancelled") }, shape = RoundedCornerShape(12.dp), color = Error400.copy(alpha = 0.1f), border = BorderStroke(1.dp, Error400.copy(alpha = 0.2f)), modifier = Modifier.weight(1f)) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) { Icon(Icons.Default.Cancel, null, tint = Error400, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Cancel", color = Error400, fontWeight = FontWeight.Bold) }
                    }
                }
                Spacer(Modifier.height(24.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(Modifier.height(16.dp))
            }
            Surface(onClick = { showDeleteConfirm = true }, shape = RoundedCornerShape(12.dp), color = Error400.copy(alpha = 0.06f), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.DeleteForever, null, tint = Error400); Spacer(Modifier.width(12.dp)); Text("Delete Project", color = Error400, fontWeight = FontWeight.SemiBold) }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
    if (showDeleteConfirm) {
        AlertDialog(onDismissRequest = { showDeleteConfirm = false }, containerColor = Neutral850, title = { Text("Delete Project?", color = Neutral100) }, text = { Text("This will permanently remove this project and all data.", color = Neutral300) },
            confirmButton = { TextButton(onClick = { showDeleteConfirm = false; onDismiss(); onDelete() }) { Text("Delete", color = Error500) } },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel", color = Neutral400) } })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordPaymentModal(wallets: List<com.nazrul.nextrack.core.domain.model.Wallet>, remaining: Double, onDismiss: () -> Unit, onConfirm: (Double, Long, String) -> Unit) {
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedWalletId by remember { mutableStateOf(wallets.firstOrNull()?.id ?: 0L) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Neutral850) {
        Column(Modifier.padding(24.dp).navigationBarsPadding()) {
            Text("Record Payment", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Neutral100)
            if (remaining > 0) Text("Remaining: ৳${remaining.toInt()}", style = MaterialTheme.typography.labelMedium, color = Warning400)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(value = amount, onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) amount = it }, label = { Text("Amount") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            if (wallets.size > 1) { Spacer(Modifier.height(10.dp)); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { wallets.take(4).forEach { w -> FilterChip(selected = selectedWalletId == w.id, onClick = { selectedWalletId = w.id }, label = { Text(w.name, style = MaterialTheme.typography.labelSmall) }) } } }
            Spacer(Modifier.height(16.dp))
            Button(onClick = { amount.toDoubleOrNull()?.let { onConfirm(it, selectedWalletId, note) } }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp), enabled = (amount.toDoubleOrNull() ?: 0.0) > 0) { Text("Record Payment", fontWeight = FontWeight.Bold) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StepDialog(title: String, initialTitle: String = "", initialDescription: String = "", onDismiss: () -> Unit, onConfirm: (String, String) -> Unit) {
    var stepTitle by remember { mutableStateOf(initialTitle) }
    var stepDesc by remember { mutableStateOf(initialDescription) }
    com.nazrul.nextrack.core.ui.components.AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp).navigationBarsPadding().imePadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = Neutral100)
            OutlinedTextField(value = stepTitle, onValueChange = { stepTitle = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = stepDesc, onValueChange = { stepDesc = it }, label = { Text("Description (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { if (stepTitle.isNotBlank()) onConfirm(stepTitle, stepDesc) },
                enabled = stepTitle.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NexTheme.colors.primary)
            ) { Text("Save", fontWeight = FontWeight.Bold) }
        }
    }
}
