package com.nazrul.nextrack.features.due

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.*
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.features.common.AddDueItemModal
import com.nazrul.nextrack.features.common.DueItemDetailModal
import com.nazrul.nextrack.features.common.RecordPaymentModal
import com.nazrul.nextrack.features.dashboard.formatToBDT

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DueDetailsScreen(
    onBack: () -> Unit,
    onNavigateToAllItems: (Long) -> Unit,
    viewModel: DueDetailsViewModel = hiltViewModel()
) {
    val due by viewModel.due.collectAsState()
    val person by viewModel.person.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    val userItems by viewModel.userItems.collectAsState()
    var showPaymentModal by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showAddItemSheet by remember { mutableStateOf(false) }
    var selectedItemForDetails by remember { mutableStateOf<DueItem?>(null) }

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
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Default.Delete, null, tint = Error400)
                    }
                }
            )
        },
        bottomBar = {
            due?.let { d ->
                if (!d.isCompleted) Surface(color = Neutral900, tonalElevation = 10.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .navigationBarsPadding(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (d.canHaveItems) {
                            OutlinedButton(
                                onClick = { showAddItemSheet = true },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(18.dp),
                                contentPadding = PaddingValues(vertical = 14.dp),
                                border = BorderStroke(1.dp, Neutral700)
                            ) {
                                Icon(Icons.Default.AddBox, null)
                                Spacer(Modifier.width(8.dp))
                                Text("Add Items", color = Neutral200)
                            }
                        }

                        Button(
                            onClick = { showPaymentModal = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(vertical = 14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Primary500)
                        ) {
                            Icon(Icons.Default.Payments, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Add Payment", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { padding ->
        due?.let { d ->
            val accentColor = if (d.type == DueType.Receivable) Success400 else Warning400

            val filteredItems = d.items.sortedByDescending { it.addedAt }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 1. Profile Header
                item { HeaderSection(person, d, accentColor) }

                // 2. Summary Card
                item {
                    Surface(color = Neutral850, shape = RoundedCornerShape(24.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SummaryColumn("Total", d.totalAmount.formatToBDT())
                            SummaryColumn("Paid", d.paidAmount.formatToBDT())
                            SummaryColumn("Remaining", d.remainingAmount.formatToBDT())
                        }
                    }
                }

                // 3. Analytics Cards
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (d.canHaveItems) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                ModernInfoCard("Total Items", "${d.items.size}", Icons.Default.Inventory2, Modifier.weight(1f))
                                ModernInfoCard("Pending", "${d.items.count { !it.isPaid }}", Icons.Default.PendingActions, Modifier.weight(1f))
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (d.canHaveItems) {
                                ModernInfoCard("Paid Items", "${d.items.count { it.isPaid }}", Icons.Default.CheckCircle, Modifier.weight(1f))
                            }
                            ModernInfoCard("Avg Payment", if (d.paymentHistory.isNotEmpty()) (d.paidAmount / d.paymentHistory.size).formatToBDT() else "৳0", Icons.Default.AccountBalanceWallet, Modifier.weight(1f))
                            if (!d.canHaveItems) {
                                ModernInfoCard("Payments", "${d.paymentHistory.size}", Icons.Default.Receipt, Modifier.weight(1f))
                            }
                        }
                    }
                }

                // 4. Progress Section
                item { ProgressSection(d, accentColor) }

                // 5. Items Section (only for Store payables)
                if (d.canHaveItems) {
                    // Quick add row — one-click item add from presets
                    if (userItems.isNotEmpty() && !d.isCompleted) {
                        item(key = "quick_add") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Quick Add", style = MaterialTheme.typography.labelMedium, color = Neutral500)
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(userItems.take(8)) { preset ->
                                        Surface(
                                            onClick = { viewModel.addItem(preset.name, 1.0, preset.price) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = Primary500.copy(alpha = 0.08f),
                                            border = BorderStroke(1.dp, Primary500.copy(alpha = 0.15f))
                                        ) {
                                            Row(
                                                Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(Icons.Default.Add, null, tint = Primary400, modifier = Modifier.size(14.dp))
                                                Text(preset.name, style = MaterialTheme.typography.labelMedium, color = Neutral200)
                                                Text("৳${preset.price.toInt()}", style = MaterialTheme.typography.labelSmall, color = Neutral500)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (filteredItems.isEmpty()) "Items" else "Recent Items",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Neutral100
                            )
                            if (filteredItems.isNotEmpty()) {
                                TextButton(onClick = { onNavigateToAllItems(d.id) }) {
                                    Text("View All", color = Primary400)
                                }
                            }
                        }
                    }

                    if (filteredItems.isEmpty()) {
                        item {
                            Surface(color = Neutral850, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Inventory2, null, tint = Neutral600, modifier = Modifier.size(32.dp))
                                    Text("No items yet", style = MaterialTheme.typography.bodyMedium, color = Neutral500)
                                    Text("Tap \"Add Items\" below or use Quick Add chips above", style = MaterialTheme.typography.labelSmall, color = Neutral600)
                                }
                            }
                        }
                    } else {
                        items(filteredItems.take(5), key = { it.id }) { item ->
                            DueItemCard(
                                item = item,
                                accentColor = accentColor,
                                onClick = { selectedItemForDetails = item }
                            )
                        }
                    }

                    if (filteredItems.size > 5) {
                        item {
                            OutlinedButton(
                                onClick = { onNavigateToAllItems(d.id) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Neutral800)
                            ) {
                                Text("Show More Items", color = Neutral400)
                            }
                        }
                    }
                }

                // 6. Payment History
                if (d.paymentHistory.isNotEmpty()) {
                    item {
                        Text("Payment History", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Neutral100)
                    }
                    itemsIndexed(d.paymentHistory.sortedByDescending { it.paidAt }) { index, payment ->
                        PaymentHistoryItem(
                            payment = payment,
                            wallet = wallets.associateBy { it.id }[payment.walletId],
                            isLast = index == d.paymentHistory.size - 1
                        )
                    }
                }

                // 7. Notes
                if (d.notes.isNotBlank()) {
                    item { NotesSection(d.notes) }
                }

                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }

    if (showPaymentModal && due != null) RecordPaymentModal(due!!, wallets, { showPaymentModal = false }) { wId, amt -> viewModel.recordPayment(amt, wId); showPaymentModal = false }
    if (showAddItemSheet) AddDueItemModal(
        items = userItems,
        onDismiss = { showAddItemSheet = false },
        onConfirm = { selections, date ->
            viewModel.addItems(selections, date)
            showAddItemSheet = false
        },
        onCreateItem = { name, price, category -> viewModel.createItem(name, price, category) }
    )
    if (showDeleteDialog) com.nazrul.nextrack.core.ui.components.DeleteConfirmDialog(
        title = "Delete Due?",
        message = "This will permanently delete this due and all its items. This cannot be undone.",
        onConfirm = { viewModel.deleteDue(); showDeleteDialog = false; onBack() },
        onDismiss = { showDeleteDialog = false }
    )
    if (selectedItemForDetails != null) DueItemDetailModal(item = selectedItemForDetails!!, onDismiss = { selectedItemForDetails = null })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DueItemCard(
    item: DueItem,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        color = Neutral850,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 1.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (item.isPaid) Success400.copy(alpha = 0.15f)
                        else accentColor.copy(alpha = 0.12f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (item.isPaid) Icons.Default.Check else Icons.Default.Inventory2,
                    null,
                    tint = if (item.isPaid) Success400 else accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Neutral100,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "${item.quantity} × ${item.unitPrice.formatToBDT()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Neutral500
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    item.totalPrice.formatToBDT(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (item.isPaid) Success400 else accentColor
                )
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (item.isPaid) Success400.copy(alpha = 0.12f)
                    else Warning400.copy(alpha = 0.12f)
                ) {
                    Text(
                        if (item.isPaid) "Paid" else "Pending",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.isPaid) Success400 else Warning400,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun ModernInfoCard(title: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Surface(color = Neutral850, shape = RoundedCornerShape(18.dp), modifier = modifier) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = Primary400, modifier = Modifier.size(20.dp))
            Column {
                Text(title, style = MaterialTheme.typography.labelSmall, color = Neutral500)
                Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Neutral100)
            }
        }
    }
}

@Composable
fun SummaryColumn(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Neutral500)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Neutral100)
    }
}

// ─── Reused Sections ──────────────────────────────────────────────────────────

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
fun NotesSection(notes: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Notes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Neutral100)
        Surface(color = Neutral850, shape = RoundedCornerShape(NexTheme.radius.md), modifier = Modifier.fillMaxWidth()) {
            Text(notes, Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium, color = Neutral300)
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
