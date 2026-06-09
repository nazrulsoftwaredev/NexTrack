package com.nazrul.nextrack.features.goals

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.ui.components.AppBottomSheet
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.DeleteConfirmDialog
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.components.heavy
import com.nazrul.nextrack.core.ui.components.rememberHaptic
import com.nazrul.nextrack.core.ui.components.items.AppTransactionItem
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT
import java.text.SimpleDateFormat
import java.util.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailsScreen(
    onBack: () -> Unit,
    viewModel: GoalDetailsViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showContributeModal by remember { mutableStateOf(false) }
    var showEditModal by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showActionSheet by remember { mutableStateOf(false) }
    val goal = uiState.goal
    val haptic = rememberHaptic()

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "Goal Details",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                },
                actions = {
                    if (goal != null) {
                        IconButton(onClick = { showActionSheet = true; haptic.heavy() }) {
                            Icon(Icons.Default.MoreVert, null, tint = colors.textPrimary)
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (goal != null && !goal.isCompleted) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = spacing.lg),
                    contentAlignment = Alignment.Center
                ) {
                    AppButton(
                        onClick = { showContributeModal = true },
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(56.dp),
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(spacing.xl))
                        Spacer(Modifier.width(spacing.sm))
                        Text("Add Contribution", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    ) { padding ->
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = colors.primary) }
        } else if (goal == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Goal not found", color = colors.textSecondary) }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(top = spacing.sm, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(spacing.lg)
            ) {
                item { GoalHeroCard(goal) }
                item { TrendCard(uiState.trendPoints, Color(goal.color)) }
                item {
                    Text(
                        "Recent Contributions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = spacing.xxl, vertical = spacing.sm)
                    )
                }
                if (uiState.recentTransactions.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(spacing.xxxl), contentAlignment = Alignment.Center) {
                            Text("No contributions yet", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                        }
                    }
                } else {
                    itemsIndexed(uiState.recentTransactions) { _, txn ->
                        AppTransactionItem(
                            category = txn.category,
                            amount = txn.amount.formatToBDT(),
                            timestamp = txn.date,
                            type = txn.type,
                            note = txn.note,
                            modifier = Modifier.padding(horizontal = spacing.xl)
                        )
                    }
                }
            }
        }
    }

    if (showContributeModal && goal != null) {
        ContributeDialog(goal.title, uiState.wallets, { showContributeModal = false }) { amt, wId -> viewModel.contribute(amt, wId); showContributeModal = false }
    }

    if (showActionSheet && goal != null) {
        com.nazrul.nextrack.core.ui.components.LongPressActionSheet(
            title = goal.title,
            subtitle = "${(goal.progress * 100).toInt()}% complete",
            actions = listOf(
                com.nazrul.nextrack.core.ui.components.LongPressAction("Edit Goal", Icons.Default.Edit) { showEditModal = true; showActionSheet = false },
                com.nazrul.nextrack.core.ui.components.LongPressAction("Delete Goal", Icons.Default.Delete, destructive = true) { showDeleteDialog = true; showActionSheet = false }
            ),
            onDismiss = { showActionSheet = false }
        )
    }

    if (showEditModal && goal != null) {
        EditGoalModal(goal = goal, onDismiss = { showEditModal = false }) { updated ->
            viewModel.updateGoal(updated); showEditModal = false
        }
    }

    if (showDeleteDialog) {
        DeleteConfirmDialog(
            title = "Delete Goal?",
            message = "This will permanently delete this goal and its progress.",
            onConfirm = { viewModel.deleteGoal { onBack() } },
            onDismiss = { showDeleteDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditGoalModal(goal: Goal, onDismiss: () -> Unit, onSave: (Goal) -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    var title by remember { mutableStateOf(goal.title) }
    var targetAmount by remember { mutableStateOf(goal.targetAmount.toLong().toString()) }

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().padding(spacing.xxl).navigationBarsPadding().imePadding(),
            verticalArrangement = Arrangement.spacedBy(spacing.xl)
        ) {
            Text("Edit Goal", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)

            AppTextField(value = title, onValueChange = { title = it }, label = "Goal Title", modifier = Modifier.fillMaxWidth())

            AppTextField(
                value = targetAmount, onValueChange = { if (it.all { c -> c.isDigit() }) targetAmount = it },
                label = "Target Amount (৳)", modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            Text("Current: ${goal.currentAmount.formatToBDT()} / ${goal.targetAmount.formatToBDT()}", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)

            Spacer(Modifier.height(spacing.xs))
            AppButton(
                text = "Save Changes",
                onClick = {
                    val target = targetAmount.toDoubleOrNull() ?: goal.targetAmount
                    onSave(goal.copy(title = title, targetAmount = target.coerceAtLeast(goal.currentAmount)))
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = title.isNotBlank() && (targetAmount.toDoubleOrNull() ?: 0.0) > 0
            )
            Spacer(Modifier.height(spacing.xxl))
        }
    }
}

@Composable
private fun GoalHeroCard(goal: Goal) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val goalColor = Color(goal.color)
    val progress = goal.progress.coerceIn(0f, 1f)
    val animProgress by animateFloatAsState(progress, tween(1200, easing = FastOutSlowInEasing), label = "prog")
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.xl),
        shape = RoundedCornerShape(radius.xl),
        color = colors.card,
        border = BorderStroke(1.dp, colors.borderSubtle),
    ) {
        Column(Modifier.padding(spacing.xxl)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = goal.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Target ${goal.targetAmount.formatToBDT()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    goal.deadline?.let {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Flag,
                                contentDescription = null,
                                tint = colors.error.copy(alpha = 0.7f),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Due ${dateFormat.format(Date(it))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.error.copy(alpha = 0.7f),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.size(72.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        progress = { animProgress },
                        modifier = Modifier.fillMaxSize(),
                        color = goalColor,
                        trackColor = goalColor.copy(alpha = 0.10f),
                        strokeWidth = 7.dp,
                        strokeCap = StrokeCap.Round
                    )
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.xxl))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text("Saved", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Text(
                        text = goal.currentAmount.formatToBDT(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Last: ${dateFormat.format(Date(goal.updatedAt))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted.copy(alpha = 0.7f)
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Remaining", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Text(
                        text = goal.remainingAmount.formatToBDT(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = goalColor
                    )
                }
            }
        }
    }
}

@Composable
private fun TrendCard(points: List<Float>, chartColor: Color) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Surface(
        Modifier.fillMaxWidth().padding(horizontal = spacing.xl),
        shape = RoundedCornerShape(radius.xl),
        color = colors.surfaceVariant,
    ) {
        Column(Modifier.padding(spacing.xl)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Growth Trend", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                Text("Cumulative", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
            }
            Spacer(Modifier.height(spacing.xxl))
            Canvas(Modifier.fillMaxWidth().height(80.dp)) {
                if (points.isEmpty()) return@Canvas
                
                val w = size.width; val h = size.height
                val pts = if (points.size == 1) listOf(0f, points[0]) else points
                val step = w / (pts.size - 1)
                
                val path = Path().apply {
                    moveTo(0f, h - pts[0] * h)
                    for (i in 0 until pts.size - 1) {
                        val x1 = i * step; val y1 = h - pts[i] * h
                        val x2 = (i + 1) * step; val y2 = h - pts[i + 1] * h
                        cubicTo((x1 + x2) / 2, y1, (x1 + x2) / 2, y2, x2, y2)
                    }
                }
                
                drawPath(Path().apply { addPath(path); lineTo(w, h); lineTo(0f, h); close() }, Brush.verticalGradient(listOf(chartColor.copy(alpha = 0.15f), Color.Transparent)))
                drawPath(path, chartColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                
                val lastX = (pts.size - 1) * step
                val lastY = h - pts.last() * h
                drawCircle(Color.White, 5.dp.toPx(), Offset(lastX, lastY))
                drawCircle(chartColor, 3.dp.toPx(), Offset(lastX, lastY))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ContributeDialog(goalTitle: String, wallets: List<Wallet>, onDismiss: () -> Unit, onConfirm: (Double, Long) -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    var amount by remember { mutableStateOf("") }
    var selectedWalletId by remember { mutableLongStateOf(wallets.firstOrNull()?.id ?: 0L) }

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(spacing.xxl)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(spacing.xl)
        ) {
            Text("Contribute", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
            Text(goalTitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)

            // Quick amount chips
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                listOf(500, 1000, 2000, 5000).forEach { amt ->
                    Surface(onClick = { amount = amt.toString() }, shape = RoundedCornerShape(radius.md), color = if (amount == amt.toString()) colors.primary.copy(alpha = 0.15f) else colors.surface, border = BorderStroke(1.dp, if (amount == amt.toString()) colors.primary.copy(0.4f) else Color.White.copy(alpha = 0.08f))) {
                        Text("+$amt", Modifier.padding(horizontal = 14.dp, vertical = spacing.sm), style = MaterialTheme.typography.labelLarge, color = if (amount == amt.toString()) colors.primary else colors.textPrimary)
                    }
                }
            }

            AppTextField(
                value = amount,
                onValueChange = { if (it.all { c -> c.isDigit() }) amount = it },
                label = "Amount (৳)",
                placeholder = "0",
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            // Wallet selection
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                Text("From Wallet", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.75f))
                wallets.forEach { w ->
                    val sel = w.id == selectedWalletId
                    Surface(onClick = { selectedWalletId = w.id }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(radius.md), color = if (sel) colors.primary.copy(alpha = 0.1f) else colors.surface, border = BorderStroke(1.dp, if (sel) colors.primary.copy(0.4f) else Color.White.copy(alpha = 0.08f))) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(w.name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                            Text(w.balance.formatToBDT(), style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        }
                    }
                }
            }

            Spacer(Modifier.height(spacing.xs))

            AppButton(
                text = "Confirm Contribution",
                onClick = { amount.toDoubleOrNull()?.let { onConfirm(it, selectedWalletId) } },
                modifier = Modifier.fillMaxWidth(),
                enabled = (amount.toDoubleOrNull() ?: 0.0) > 0
            )

            Spacer(Modifier.height(spacing.xxl))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun GoalDetailsScreenPreview() {
    val sampleGoal = Goal(
        id = 1,
        title = "Dream House",
        targetAmount = 5000000.0,
        currentAmount = 1250000.0,
        deadline = System.currentTimeMillis() + 31536000000L,
        updatedAt = System.currentTimeMillis() - 86400000L,
        color = 0xFF2196F3.toInt()
    )
    val sampleTransactions = listOf(
        Transaction(id = 1, walletId = 1, amount = 50000.0, date = System.currentTimeMillis(), category = "Goal: Dream House", type = "Expense", note = "Monthly saving"),
        Transaction(id = 2, walletId = 1, amount = 25000.0, date = System.currentTimeMillis() - 172800000L, category = "Goal: Dream House", type = "Expense", note = "Bonus contribution")
    )
    
    NexTrackTheme {
        Surface(color = NexTheme.colors.background) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { GoalHeroCard(goal = sampleGoal) }
                item { TrendCard(points = listOf(0.1f, 0.15f, 0.25f), chartColor = Color(sampleGoal.color)) }
                item {
                    Text(
                        "Recent Contributions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = NexTheme.colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                    )
                }
                itemsIndexed(sampleTransactions) { _, txn ->
                    AppTransactionItem(
                        category = txn.category,
                        amount = txn.amount.formatToBDT(),
                        timestamp = txn.date,
                        type = txn.type,
                        note = txn.note,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}
