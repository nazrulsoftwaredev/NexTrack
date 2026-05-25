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
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.features.common.AddDueItemModal
import com.nazrul.nextrack.features.common.DueItemDetailModal
import com.nazrul.nextrack.features.common.RecordPaymentModal
import com.nazrul.nextrack.features.dashboard.formatToBDT
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DueDetailsScreen(
    onBack: () -> Unit,
    onNavigateToAllItems: (Long) -> Unit,
    viewModel: DueDetailsViewModel = hiltViewModel()
) {
    val due by viewModel.due.collectAsStateWithLifecycle()
    val person by viewModel.person.collectAsStateWithLifecycle()
    val wallets by viewModel.wallets.collectAsStateWithLifecycle()
    val userItems by viewModel.userItems.collectAsStateWithLifecycle()
    var showPaymentModal by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showAddItemSheet by remember { mutableStateOf(false) }
    var selectedItemForDetails by remember { mutableStateOf<DueItem?>(null) }

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Due Details",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Default.Delete, null, tint = colors.error)
                    }
                }
            )
        },
        bottomBar = {
            due?.let { d ->
                if (!d.isCompleted) Surface(color = colors.background, tonalElevation = 10.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.lg)
                            .navigationBarsPadding(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.md)
                    ) {
                        if (d.canHaveItems) {
                            OutlinedButton(
                                onClick = { showAddItemSheet = true },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(radius.lg),
                                contentPadding = PaddingValues(vertical = spacing.md),
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Icon(Icons.Default.AddBox, null, tint = colors.textPrimary)
                                Spacer(Modifier.width(spacing.sm))
                                Text("Add Items", color = colors.textPrimary)
                            }
                        }

                        AppButton(
                            onClick = { showPaymentModal = true },
                            modifier = Modifier.weight(1f),
                            containerColor = colors.primary
                        ) {
                            Icon(Icons.Default.Payments, null)
                            Spacer(Modifier.width(spacing.sm))
                            Text("Add Payment", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { padding ->
        due?.let { d ->
            val accentColor = if (d.type == DueType.Receivable) colors.success else colors.warning

            val filteredItems = d.items.sortedByDescending { it.addedAt }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.xl)
            ) {
                // 1. Profile Header
                item { HeaderSection(person, d, accentColor) }

                // 2. Summary Card
                item {
                    Surface(
                        color = colors.card,
                        shape = RoundedCornerShape(radius.xl),
                        border = BorderStroke(1.dp, colors.borderSubtle)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(spacing.lg),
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
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                        if (d.canHaveItems) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                                ModernInfoCard("Total Items", "${d.items.size}", Icons.Default.Inventory2, Modifier.weight(1f))
                                ModernInfoCard("Pending", "${d.items.count { !it.isPaid }}", Icons.Default.PendingActions, Modifier.weight(1f))
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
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
                            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                                Text("Quick Add", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                                ) {
                                    items(userItems.take(8)) { preset ->
                                        Surface(
                                            onClick = { viewModel.addItem(preset.name, 1.0, preset.price) },
                                            shape = RoundedCornerShape(radius.md),
                                            color = colors.primary.copy(alpha = 0.08f),
                                            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.15f))
                                        ) {
                                            Row(
                                                Modifier.padding(horizontal = spacing.md, vertical = spacing.sm),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                                            ) {
                                                Icon(Icons.Default.Add, null, tint = colors.primary, modifier = Modifier.size(spacing.md))
                                                Text(preset.name, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                                                Text(preset.price.formatToBDT(), style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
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
                                color = colors.textPrimary
                            )
                            if (filteredItems.isNotEmpty()) {
                                TextButton(onClick = { onNavigateToAllItems(d.id) }) {
                                    Text("View All", color = colors.primary)
                                }
                            }
                        }
                    }

                    if (filteredItems.isEmpty()) {
                        item {
                            Surface(
                                color = colors.card,
                                shape = RoundedCornerShape(radius.lg),
                                border = BorderStroke(1.dp, colors.borderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(spacing.xxl), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                                    Icon(Icons.Default.Inventory2, null, tint = colors.textMuted, modifier = Modifier.size(spacing.xxxl))
                                    Text("No items yet", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                                    Text("Tap \"Add Items\" below or use Quick Add chips above", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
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
                                shape = RoundedCornerShape(radius.md),
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Text("Show More Items", color = colors.textSecondary)
                            }
                        }
                    }
                }

                // 6. Payment History
                if (d.paymentHistory.isNotEmpty()) {
                    item {
                        Text("Payment History", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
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
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Surface(
        color = colors.card,
        shape = RoundedCornerShape(radius.lg),
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, colors.borderSubtle),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (item.isPaid) colors.success.copy(alpha = 0.15f)
                        else accentColor.copy(alpha = 0.12f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (item.isPaid) Icons.Default.Check else Icons.Default.Inventory2,
                    null,
                    tint = if (item.isPaid) colors.success else accentColor,
                    modifier = Modifier.size(spacing.xl)
                )
            }

            Spacer(Modifier.width(spacing.md))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "${item.quantity} × ${item.unitPrice.formatToBDT()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    item.totalPrice.formatToBDT(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (item.isPaid) colors.success else accentColor
                )
                Spacer(Modifier.height(spacing.xs))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = (if (item.isPaid) colors.success else colors.warning).copy(alpha = 0.12f)
                ) {
                    Text(
                        if (item.isPaid) "Paid" else "Pending",
                        modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.xs),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.isPaid) colors.success else colors.warning,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun ModernInfoCard(title: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Surface(
        color = colors.card,
        shape = RoundedCornerShape(radius.lg),
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = modifier
    ) {
        Column(Modifier.padding(spacing.lg), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            Icon(icon, null, tint = colors.primary, modifier = Modifier.size(spacing.xl))
            Column {
                Text(title, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            }
        }
    }
}

@Composable
fun SummaryColumn(label: String, value: String) {
    val colors = NexTheme.colors
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
    }
}

// ─── Reused Sections ──────────────────────────────────────────────────────────

@Composable
fun HeaderSection(person: NetworkEntity?, due: Due, accentColor: Color) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(accentColor.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
            Text(person?.name?.take(1)?.uppercase() ?: "?", style = MaterialTheme.typography.headlineLarge, color = accentColor, fontWeight = FontWeight.Bold)
        }
        Text(person?.name ?: "Unknown", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
        Surface(color = accentColor.copy(alpha = 0.1f), shape = RoundedCornerShape(radius.sm)) {
            Text(due.type.name.uppercase(), Modifier.padding(horizontal = spacing.md, vertical = 3.dp), style = MaterialTheme.typography.labelMedium, color = accentColor, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(spacing.xs))
        Text(due.remainingAmount.formatToBDT(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = if (due.isCompleted) colors.success else colors.textPrimary)
        Text(if (due.isCompleted) "Fully Settled" else "Remaining", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
    }
}

@Composable
fun ProgressSection(due: Due, accentColor: Color) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Progress", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            Text("${(due.progress * 100).toInt()}%", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accentColor)
        }
        LinearProgressIndicator(progress = { due.progress }, Modifier.fillMaxWidth().height(spacing.sm).clip(CircleShape), color = accentColor, trackColor = colors.surfaceVariant)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Paid: ${due.paidAmount.formatToBDT()}", style = MaterialTheme.typography.labelMedium, color = colors.success)
            Text("Total: ${due.totalAmount.formatToBDT()}", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
        }
    }
}

@Composable
fun NotesSection(notes: String) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Text("Notes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
        Surface(
            color = colors.card,
            shape = RoundedCornerShape(radius.md),
            border = BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(notes, Modifier.padding(spacing.md), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
        }
    }
}

@Composable
fun PaymentHistoryItem(payment: DuePayment, wallet: Wallet?, isLast: Boolean) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Row(Modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(spacing.xl)) {
            Box(Modifier.size(spacing.sm).clip(CircleShape).background(colors.success))
            if (!isLast) Box(Modifier.width(2.dp).weight(1f).background(colors.divider))
        }
        Spacer(Modifier.width(spacing.md))
        Surface(
            shape = RoundedCornerShape(radius.md),
            color = colors.card,
            border = BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier.weight(1f).padding(bottom = spacing.md)
        ) {
            Row(Modifier.fillMaxWidth().padding(spacing.md), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(spacing.xxxl).clip(CircleShape).background(colors.success.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Payments, null, tint = colors.success, modifier = Modifier.size(spacing.lg))
                    }
                    Spacer(Modifier.width(spacing.md))
                    Column {
                        Text(payment.amount.formatToBDT(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                        Text("${payment.paidAt.toReadableDate()} • ${wallet?.name ?: "Unknown"}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                }
                Text("Paid", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.success)
            }
        }
    }
}
