package com.nazrul.nextrack.features.work.details

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.NetworkEntity
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.model.WorkLogStep
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.common.AddProjectExpenseModal
import com.nazrul.nextrack.features.common.CloseProjectModal
import com.nazrul.nextrack.features.dashboard.formatToBDT
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailsScreen(
    onBack: () -> Unit,
    viewModel: ProjectDetailsViewModel = hiltViewModel()
) {
    val project by viewModel.project.collectAsState()
    val client by viewModel.client.collectAsState()
    val steps by viewModel.steps.collectAsState()
    val transactions by viewModel.projectTransactions.collectAsState()
    val wallets by viewModel.wallets.collectAsState()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showExpenseModal by remember { mutableStateOf(false) }
    var showCloseModal by remember { mutableStateOf(false) }

    val colors = NexTheme.colors

    Scaffold(
        containerColor = NexTheme.colors.background,
        topBar = {
            AppTopBar(
                title = "Project Tracker",
                subtitle = project?.category ?: "Details",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Neutral200)
                    }
                },
                actions = {
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Default.Delete, null, tint = Error400)
                    }
                }
            )
        },
        bottomBar = {
            project?.let { p ->
                if (p.status != "Completed") {
                    Surface(
                        color = colors.surface.copy(alpha = 0.95f),
                        tonalElevation = 8.dp,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                                .navigationBarsPadding(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showExpenseModal = true },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Primary400.copy(alpha = 0.3f))
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ReceiptLong, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Add Expense", color = Primary400)
                            }

                            Button(
                                onClick = { showCloseModal = true },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Success400)
                            ) {
                                Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(18.dp), tint = Color.Black)
                                Spacer(Modifier.width(8.dp))
                                Text("Finish Project", fontWeight = FontWeight.Bold, color = Color.Black)
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        project?.let { p ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                // Glow Background
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(NexTheme.colors.primary.copy(alpha = 0.1f), Color.Transparent)
                            )
                        )
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // 1. Progress Header
                    item {
                        ProjectHeaderCard(p)
                    }

                    // 2. Client Info
                    item {
                        ClientCard(client)
                    }

                    // 3. Financial Summary
                    item {
                        FinancialCard(p, transactions)
                    }

                    // 4. Workflow Stepper
                    if (steps.isNotEmpty()) {
                        item {
                            Text("Project Milestones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Neutral100)
                        }
                        items(steps, key = { it.id }) { step ->
                            val isLast = step == steps.last()
                            WorkflowStepItem(
                                step = step,
                                isLast = isLast,
                                onToggle = { viewModel.toggleStep(step) }
                            )
                        }
                    } else {
                        item {
                            EmptyWorkflowState()
                        }
                    }

                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = Neutral850,
            title = { Text("Delete Project?", color = Neutral100) },
            text = { Text("This will permanently remove this project and all tracking data.", color = Neutral300) },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteProject(); onBack() }) {
                    Text("Delete", color = Error500)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel", color = Neutral400)
                }
            }
        )
    }

    if (showExpenseModal) {
        AddProjectExpenseModal(
            wallets = wallets,
            onDismiss = { showExpenseModal = false },
            onConfirm = { amt, cat, wId, note ->
                viewModel.addExpense(amt, cat, wId, note)
                showExpenseModal = false
            }
        )
    }

    if (showCloseModal) {
        CloseProjectModal(
            wallets = wallets,
            onDismiss = { showCloseModal = false },
            onConfirm = { finalCost, wId ->
                viewModel.finishProject(finalCost, wId)
                showCloseModal = false
            }
        )
    }
}

@Composable
private fun FinancialCard(project: WorkLog, transactions: List<com.nazrul.nextrack.core.domain.model.Transaction>) {
    val totalExpense = transactions.sumOf { it.amount }
    
    Surface(
        shape = RoundedCornerShape(NexTheme.radius.xl),
        color = Neutral850.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.03f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("Financial Summary", style = MaterialTheme.typography.labelMedium, color = Neutral400)
            Spacer(Modifier.height(12.dp))
            
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Budget", style = MaterialTheme.typography.labelSmall, color = Neutral500)
                    Text(project.income.formatToBDT(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = Success400)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Total Expense", style = MaterialTheme.typography.labelSmall, color = Neutral500)
                    Text(totalExpense.formatToBDT(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = Error400)
                }
            }
            
            if (transactions.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
                Spacer(Modifier.height(12.dp))
                
                transactions.take(3).forEach { txn ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(txn.category, style = MaterialTheme.typography.bodySmall, color = Neutral300)
                        Text(txn.amount.formatToBDT(), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = Neutral200)
                    }
                }
                
                if (transactions.size > 3) {
                    Text("+ ${transactions.size - 3} more expenses", style = MaterialTheme.typography.labelSmall, color = Neutral500, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun ProjectHeaderCard(project: WorkLog) {
    Surface(
        shape = RoundedCornerShape(NexTheme.radius.xl),
        color = Neutral850.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(project.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = Neutral100)
                    Text(project.category, style = MaterialTheme.typography.labelMedium, color = NexTheme.colors.primary)
                }
                Surface(
                    color = Success400.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "৳${project.income.toInt()}",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        color = Success400,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
            
            Spacer(Modifier.height(24.dp))
            
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Completion Progress", style = MaterialTheme.typography.labelSmall, color = Neutral400)
                Text("${project.progress}%", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NexTheme.colors.primary)
            }
            
            Spacer(Modifier.height(8.dp))
            
            LinearProgressIndicator(
                progress = { project.progress / 100f },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                color = NexTheme.colors.primary,
                trackColor = Color.White.copy(alpha = 0.05f)
            )
        }
    }
}

@Composable
private fun ClientCard(client: NetworkEntity?) {
    Surface(
        shape = RoundedCornerShape(NexTheme.radius.lg),
        color = Color.White.copy(alpha = 0.03f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(NexTheme.colors.primary.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Person, null, tint = NexTheme.colors.primary)
            }
            
            Spacer(Modifier.width(16.dp))
            
            Column(Modifier.weight(1f)) {
                Text(client?.name ?: "Unknown Client", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = Neutral100)
                Text(client?.phone ?: "No phone number", style = MaterialTheme.typography.labelSmall, color = Neutral400)
            }
            
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = { /* Call */ }) {
                    Icon(Icons.Default.Call, null, tint = Neutral300, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = { /* Chat */ }) {
                    Icon(Icons.AutoMirrored.Filled.Chat, null, tint = Neutral300, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun WorkflowStepItem(
    step: WorkLogStep,
    isLast: Boolean,
    onToggle: () -> Unit
) {
    val tint = if (step.isCompleted) Success400 else Neutral600
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(32.dp)
        ) {
            Icon(
                imageVector = if (step.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(48.dp)
                        .background(tint.copy(alpha = 0.2f))
                )
            }
        }
        
        Spacer(Modifier.width(16.dp))
        
        Column(Modifier.weight(1f).padding(bottom = 24.dp)) {
            Text(
                text = step.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (step.isCompleted) FontWeight.Medium else FontWeight.Normal,
                color = if (step.isCompleted) Neutral100 else Neutral400
            )
            if (step.description.isNotBlank()) {
                Text(step.description, style = MaterialTheme.typography.labelSmall, color = Neutral500)
            }
            if (step.isCompleted && step.completedAt != null) {
                val completedTime = step.completedAt!!
                val dateStr = remember(completedTime) {
                    SimpleDateFormat("MMM dd, h:mm a", Locale.getDefault()).format(Date(completedTime))
                }
                Text(
                    "Completed on $dateStr",
                    style = MaterialTheme.typography.labelSmall,
                    color = Success400.copy(alpha = 0.7f),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyWorkflowState() {
    Surface(
        shape = RoundedCornerShape(NexTheme.radius.lg),
        color = Color.White.copy(alpha = 0.02f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.03f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.Route, null, modifier = Modifier.size(48.dp), tint = Neutral700)
            Spacer(Modifier.height(16.dp))
            Text("No milestones defined", color = Neutral400, style = MaterialTheme.typography.bodyMedium)
            Text("Set up a workflow for this category in settings", color = Neutral500, style = MaterialTheme.typography.labelSmall)
        }
    }
}
