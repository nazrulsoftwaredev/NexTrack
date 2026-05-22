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
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailsScreen(
    onBack: () -> Unit,
    viewModel: GoalDetailsViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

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
                item { GoalInsights(goal) }
                item { TrendCard(goal) }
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
                    itemsIndexed(uiState.recentTransactions) { i, txn ->
                        ContributionRow(txn, i == uiState.recentTransactions.lastIndex)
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

            Text("Current: ${goal.currentAmount.toLong()} / ${goal.targetAmount.toLong()}", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)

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
    val animProgress by animateFloatAsState(goal.progress, tween(1200, easing = FastOutSlowInEasing), label = "prog")

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.xl),
        shape = RoundedCornerShape(radius.xl),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            Modifier.background(
                Brush.linearGradient(
                    listOf(goalColor.copy(alpha = 0.2f), colors.surfaceVariant, colors.background)
                )
            )
        ) {
            Column(Modifier.padding(spacing.xxl), horizontalAlignment = Alignment.CenterHorizontally) {
                // Header
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(spacing.xxxl).background(goalColor.copy(alpha = 0.15f), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(getGoalIcon(goal.title), null, tint = goalColor, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(spacing.md))
                    Text(goal.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                }

                Spacer(Modifier.height(spacing.xxxl))

                // Progress Ring
                Box(Modifier.size(160.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = spacing.md.toPx()
                        drawArc(colors.border.copy(alpha = 0.3f), 0f, 360f, false, style = Stroke(stroke, cap = StrokeCap.Round))
                        drawArc(
                            brush = Brush.sweepGradient(listOf(goalColor.copy(alpha = 0.5f), goalColor, goalColor)),
                            startAngle = -90f,
                            sweepAngle = animProgress * 360f,
                            useCenter = false,
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${(animProgress * 100).roundToInt()}%", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
                        val motivationalText = when {
                            animProgress < 0.2f -> "Just started! 🚀"
                            animProgress < 0.5f -> "Moving steady! 💪"
                            animProgress < 0.8f -> "Almost there! ✨"
                            else -> "Great progress! 🏆"
                        }
                        Text(motivationalText, style = MaterialTheme.typography.labelSmall, color = goalColor.copy(alpha = 0.8f))
                    }
                }

                Spacer(Modifier.height(spacing.xxl))

                Text(goal.currentAmount.formatToBDT(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                Text("of ${goal.targetAmount.formatToBDT()} target", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)

                Spacer(Modifier.height(spacing.xxl))

                // Integrated Stats
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(radius.md)).background(colors.textPrimary.copy(alpha = 0.03f)).padding(spacing.lg),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CompactStatItem("Remaining", goal.remainingAmount.formatToBDT(), colors.error, Icons.Rounded.ArrowDownward)
                    Box(Modifier.width(1.dp).height(spacing.xxl).background(colors.border).align(Alignment.CenterVertically))
                    CompactStatItem("Saved", goal.currentAmount.formatToBDT(), colors.success, Icons.Rounded.ArrowUpward)
                    
                    val daysLeft = goal.deadline?.let { ((it - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(1) }
                    if (daysLeft != null) {
                        Box(Modifier.width(1.dp).height(spacing.xxl).background(colors.border).align(Alignment.CenterVertically))
                        CompactStatItem("Days Left", daysLeft.toString(), colors.accent, Icons.Rounded.Timer)
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactStatItem(label: String, value: String, color: Color, icon: ImageVector) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = color.copy(alpha = 0.7f), modifier = Modifier.size(10.dp))
            Spacer(Modifier.width(spacing.xs))
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
        }
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
    }
}

@Composable
private fun GoalInsights(goal: Goal) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Surface(
        Modifier.fillMaxWidth().padding(horizontal = spacing.xl),
        shape = RoundedCornerShape(radius.xl),
        color = colors.surfaceVariant,
    ) {
        Column(Modifier.padding(spacing.xl)) {
            Text("Goal Insights", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            Spacer(Modifier.height(spacing.xl))
            
            val daysLeft = goal.deadline?.let { ((it - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(1) } ?: 30L
            val dailyPace = goal.remainingAmount / daysLeft
            
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                InsightItem("Daily Pace", dailyPace.formatToBDT() + "/day", colors.textPrimary)
                InsightItem("Est. Completion", goal.deadline?.let { SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(Date(it)) } ?: "No deadline", colors.accent)
            }
            
            Spacer(Modifier.height(spacing.lg))
            HorizontalDivider(color = colors.border, thickness = 0.5.dp)
            Spacer(Modifier.height(spacing.lg))
            
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                InsightItem("Consistency", "High 🔥", colors.success)
                InsightItem("Probability", "Likely ✨", colors.primary)
            }
        }
    }
}

@Composable
private fun InsightItem(label: String, value: String, valueColor: Color) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
        Spacer(Modifier.height(spacing.xs))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

@Composable
private fun TrendCard(goal: Goal) {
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
                Text("Savings Trend", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                Text("Last 7 days", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
            }
            Spacer(Modifier.height(spacing.xxl))
            Canvas(Modifier.fillMaxWidth().height(72.dp)) {
                val w = size.width; val h = size.height
                val pts = listOf(0.1f, 0.25f, 0.2f, 0.4f, 0.55f, 0.5f, 0.75f, goal.progress.coerceIn(0f, 1f))
                val step = w / (pts.size - 1)
                
                val path = Path().apply {
                    moveTo(0f, h - pts[0] * h)
                    for (i in 0 until pts.size - 1) {
                        val x1 = i * step; val y1 = h - pts[i] * h
                        val x2 = (i + 1) * step; val y2 = h - pts[i + 1] * h
                        cubicTo((x1 + x2) / 2, y1, (x1 + x2) / 2, y2, x2, y2)
                    }
                }
                
                drawPath(Path().apply { addPath(path); lineTo(w, h); lineTo(0f, h); close() }, Brush.verticalGradient(listOf(colors.primary.copy(alpha = 0.15f), Color.Transparent)))
                drawPath(path, colors.primary, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                
                val lastX = (pts.size - 1) * step
                val lastY = h - pts.last() * h
                drawCircle(Color.White, 5.dp.toPx(), Offset(lastX, lastY))
                drawCircle(colors.primary, 3.dp.toPx(), Offset(lastX, lastY))
            }
        }
    }
}

@Composable
private fun ContributionRow(txn: Transaction, isLast: Boolean) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Row(Modifier.fillMaxWidth().padding(horizontal = spacing.xxl, vertical = spacing.xs), verticalAlignment = Alignment.CenterVertically) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(spacing.xl)) {
            Box(Modifier.size(10.dp).background(colors.success.copy(alpha = 0.2f), CircleShape), contentAlignment = Alignment.Center) {
                Box(Modifier.size(spacing.xs).background(colors.success, CircleShape))
            }
            if (!isLast) Box(Modifier.width(1.dp).height(48.dp).background(Brush.verticalGradient(listOf(colors.border, Color.Transparent))))
        }
        Spacer(Modifier.width(spacing.lg))
        Surface(shape = RoundedCornerShape(radius.md), color = colors.surfaceVariant, border = BorderStroke(0.5.dp, colors.border), modifier = Modifier.weight(1f)) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(txn.note.ifBlank { "Contribution" }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                    Text(SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(txn.date)), style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                }
                Text("+${txn.amount.formatToBDT()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.success)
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

private fun getGoalIcon(title: String): ImageVector {
    val t = title.lowercase()
    return when {
        t.contains("vacation") || t.contains("travel") -> Icons.Rounded.Flight
        t.contains("car") -> Icons.Rounded.DirectionsCar
        t.contains("laptop") || t.contains("computer") -> Icons.Rounded.Laptop
        t.contains("home") || t.contains("house") -> Icons.Rounded.Home
        t.contains("education") || t.contains("study") -> Icons.Rounded.School
        t.contains("phone") -> Icons.Rounded.Smartphone
        t.contains("investment") -> Icons.AutoMirrored.Rounded.TrendingUp
        else -> Icons.Rounded.Savings
    }
}
