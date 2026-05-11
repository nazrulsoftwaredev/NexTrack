package com.nazrul.nextrack.features.due

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.*
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.features.common.RecordPaymentModal
import com.nazrul.nextrack.features.dashboard.formatToBDT

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DueDetailsScreen(onBack: () -> Unit, viewModel: DueDetailsViewModel = hiltViewModel()) {
    val due by viewModel.due.collectAsState()
    val person by viewModel.person.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    var showPaymentModal by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Neutral900,
        topBar = {
            AppTopBar(
                title = "Due Details",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Neutral200)
                    }
                },
                actions = {
                    IconButton(onClick = {}) { Icon(Icons.Default.Edit, null, tint = Neutral300) }
                    IconButton(onClick = { showDeleteDialog = true }) { Icon(Icons.Default.Delete, null, tint = Error400) }
                }
            )
        },
        bottomBar = {
            due?.let { d ->
                if (!d.isCompleted) Surface(Modifier.fillMaxWidth(), color = Neutral850, tonalElevation = 8.dp) {
                    Button(onClick = { showPaymentModal = true }, Modifier.fillMaxWidth().padding(16.dp).navigationBarsPadding(), shape = RoundedCornerShape(NexTheme.radius.sm), contentPadding = PaddingValues(14.dp), colors = ButtonDefaults.buttonColors(containerColor = Primary500)) {
                        Icon(Icons.Default.Payments, null); Spacer(Modifier.width(8.dp))
                        Text(if (d.type == DueType.Receivable) "Collect Payment" else "Make Payment", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { padding ->
        due?.let { d ->
            val accentColor = if (d.type == DueType.Receivable) Success400 else Warning400
            Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                HeaderSection(person, d, accentColor)
                ProgressSection(d, accentColor)
                AnalyticsSection(d)
                if (d.notes.isNotBlank()) NotesSection(d.notes)
                if (d.paymentHistory.isNotEmpty()) PaymentHistorySection(d, wallets.associateBy { it.id }, accentColor)
                Spacer(Modifier.height(80.dp))
            }
        }
    }

    if (showPaymentModal && due != null) RecordPaymentModal(due!!, wallets, { showPaymentModal = false }) { wId, amt -> viewModel.recordPayment(amt, wId); showPaymentModal = false }
    if (showDeleteDialog) AlertDialog(
        onDismissRequest = { showDeleteDialog = false }, containerColor = Neutral850,
        title = { Text("Delete Due?", color = Neutral100) }, text = { Text("This cannot be undone.", color = Neutral300) },
        confirmButton = { TextButton(onClick = { viewModel.deleteDue(); showDeleteDialog = false; onBack() }, colors = ButtonDefaults.textButtonColors(contentColor = Error400)) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") } }
    )
}

@Composable
fun HeaderSection(person: NetworkEntity?, due: Due, accentColor: Color) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(accentColor.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
            Text(person?.name?.take(1)?.uppercase() ?: "?", style = MaterialTheme.typography.headlineLarge, color = accentColor, fontWeight = FontWeight.Bold)
        }
        Text(person?.name ?: "Unknown", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Neutral100)
        Surface(color = accentColor.copy(alpha = 0.1f), shape = RoundedCornerShape(6.dp)) {
            Text(due.type.name.uppercase(), Modifier.padding(horizontal = 10.dp, vertical = 3.dp), style = MaterialTheme.typography.labelMedium, color = accentColor, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        Text(due.remainingAmount.formatToBDT(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = if (due.isCompleted) Success400 else Neutral100)
        Text(if (due.isCompleted) "Fully Settled" else "Remaining", style = MaterialTheme.typography.labelLarge, color = Neutral500)
    }
}

@Composable
fun ProgressSection(due: Due, accentColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Progress", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Neutral100)
            Text("${(due.progress * 100).toInt()}%", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accentColor)
        }
        LinearProgressIndicator(progress = { due.progress }, Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = accentColor, trackColor = Neutral750)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Paid: ${due.paidAmount.formatToBDT()}", style = MaterialTheme.typography.labelMedium, color = Success400)
            Text("Total: ${due.totalAmount.formatToBDT()}", style = MaterialTheme.typography.labelMedium, color = Neutral500)
        }
    }
}

@Composable
fun AnalyticsSection(due: Due) {
    Surface(color = Neutral850, shape = RoundedCornerShape(NexTheme.radius.lg)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Insights", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Neutral200)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                InsightItem("Avg. Payment", if (due.paymentHistory.isNotEmpty()) (due.paidAmount / due.paymentHistory.size).formatToBDT() else "৳0", Modifier.weight(1f))
                InsightItem("Frequency", "${due.paymentHistory.size} payments", Modifier.weight(1f))
            }
            InsightItem("Last Payment", due.paymentHistory.maxOfOrNull { it.paidAt }?.getRelativeDate() ?: "None", Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun InsightItem(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Neutral500)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Neutral100)
    }
}

@Composable
fun NotesSection(notes: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Notes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Neutral100)
        Surface(color = Neutral850, shape = RoundedCornerShape(NexTheme.radius.md), modifier = Modifier.fillMaxWidth()) {
            Text(notes, Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium, color = Neutral300)
        }
    }
}

@Composable
fun PaymentHistorySection(due: Due, walletMap: Map<Long, Wallet>, accentColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Payment History", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Neutral100)
        due.paymentHistory.sortedByDescending { it.paidAt }.forEachIndexed { i, payment ->
            PaymentHistoryItem(payment, walletMap[payment.walletId], i == due.paymentHistory.size - 1)
        }
    }
}

@Composable
fun PaymentHistoryItem(payment: DuePayment, wallet: Wallet?, isLast: Boolean) {
    Row(Modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(20.dp)) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(Success400))
            if (!isLast) Box(Modifier.width(2.dp).weight(1f).background(Neutral700))
        }
        Spacer(Modifier.width(12.dp))
        Surface(shape = RoundedCornerShape(NexTheme.radius.md), color = Neutral850, modifier = Modifier.weight(1f).padding(bottom = 10.dp)) {
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(32.dp).clip(CircleShape).background(Success400.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Payments, null, tint = Success400, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(payment.amount.formatToBDT(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Neutral100)
                        Text("${payment.paidAt.toReadableDate()} • ${wallet?.name ?: "Unknown"}", style = MaterialTheme.typography.labelSmall, color = Neutral500)
                    }
                }
                Text("Paid", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Success400)
            }
        }
    }
}
