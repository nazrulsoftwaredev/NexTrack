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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.domain.model.Transaction
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailsScreen(
    onBack: () -> Unit,
    viewModel: GoalDetailsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showContributeModal by remember { mutableStateOf(false) }
    val goal = uiState.goal

    Scaffold(
        containerColor = Neutral900,
        topBar = {
            TopAppBar(
                title = { Text("Goal Details", color = Neutral100, fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Neutral200) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        bottomBar = {
            if (goal != null && !goal.isCompleted) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = { showContributeModal = true },
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(56.dp),
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Primary500,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Add Contribution", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    ) { padding ->
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Primary500) }
        } else if (goal == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Goal not found", color = Neutral400) }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { GoalHeroCard(goal) }
                item { GoalInsights(goal) }
                item { TrendCard(goal) }
                item {
                    Text(
                        "Recent Contributions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Neutral100,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                    )
                }
                if (uiState.recentTransactions.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text("No contributions yet", style = MaterialTheme.typography.bodyMedium, color = Neutral500)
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
}

@Composable
private fun GoalHeroCard(goal: Goal) {
    val goalColor = Color(goal.color)
    val animProgress by animateFloatAsState(goal.progress, tween(1200, easing = FastOutSlowInEasing), label = "prog")

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        shape = RoundedCornerShape(NexTheme.radius.xl),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            Modifier.background(
                Brush.linearGradient(
                    listOf(goalColor.copy(alpha = 0.2f), Neutral850, Neutral900)
                )
            )
        ) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                // Header
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(32.dp).background(goalColor.copy(alpha = 0.15f), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(getGoalIcon(goal.title), null, tint = goalColor, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(goal.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Neutral100)
                }

                Spacer(Modifier.height(32.dp))

                // Progress Ring
                Box(Modifier.size(160.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = 12.dp.toPx()
                        drawArc(Neutral750.copy(alpha = 0.3f), 0f, 360f, false, style = Stroke(stroke, cap = StrokeCap.Round))
                        drawArc(
                            brush = Brush.sweepGradient(listOf(goalColor.copy(alpha = 0.5f), goalColor, goalColor)),
                            startAngle = -90f,
                            sweepAngle = animProgress * 360f,
                            useCenter = false,
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${(animProgress * 100).roundToInt()}%", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.ExtraBold, color = Neutral100)
                        val motivationalText = when {
                            animProgress < 0.2f -> "Just started! 🚀"
                            animProgress < 0.5f -> "Moving steady! 💪"
                            animProgress < 0.8f -> "Almost there! ✨"
                            else -> "Great progress! 🏆"
                        }
                        Text(motivationalText, style = MaterialTheme.typography.labelSmall, color = goalColor.copy(alpha = 0.8f))
                    }
                }

                Spacer(Modifier.height(24.dp))

                Text(goal.currentAmount.formatToBDT(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Neutral100)
                Text("of ${goal.targetAmount.formatToBDT()} target", style = MaterialTheme.typography.bodySmall, color = Neutral400)

                Spacer(Modifier.height(24.dp))

                // Integrated Stats
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(NexTheme.radius.md)).background(Neutral100.copy(alpha = 0.03f)).padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CompactStatItem("Remaining", goal.remainingAmount.formatToBDT(), Error400, Icons.Rounded.ArrowDownward)
                    Box(Modifier.width(1.dp).height(24.dp).background(Neutral750).align(Alignment.CenterVertically))
                    CompactStatItem("Saved", goal.currentAmount.formatToBDT(), Success400, Icons.Rounded.ArrowUpward)
                    
                    val daysLeft = goal.deadline?.let { ((it - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(1) }
                    if (daysLeft != null) {
                        Box(Modifier.width(1.dp).height(24.dp).background(Neutral750).align(Alignment.CenterVertically))
                        CompactStatItem("Days Left", daysLeft.toString(), Accent400, Icons.Rounded.Timer)
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactStatItem(label: String, value: String, color: Color, icon: ImageVector) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = color.copy(alpha = 0.7f), modifier = Modifier.size(10.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = Neutral500)
        }
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Neutral100)
    }
}

@Composable
private fun GoalInsights(goal: Goal) {
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        shape = RoundedCornerShape(NexTheme.radius.xl),
        color = Neutral850,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.03f))
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("Goal Insights", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Neutral100)
            Spacer(Modifier.height(20.dp))
            
            val daysLeft = goal.deadline?.let { ((it - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(1) } ?: 30L
            val dailyPace = goal.remainingAmount / daysLeft
            
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                InsightItem("Daily Pace", dailyPace.formatToBDT() + "/day", Neutral100)
                InsightItem("Est. Completion", goal.deadline?.let { SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(Date(it)) } ?: "No deadline", Accent400)
            }
            
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = Neutral750, thickness = 0.5.dp)
            Spacer(Modifier.height(16.dp))
            
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                InsightItem("Consistency", "High 🔥", Success400)
                InsightItem("Probability", "Likely ✨", Primary400)
            }
        }
    }
}

@Composable
private fun InsightItem(label: String, value: String, valueColor: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Neutral500)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

@Composable
private fun TrendCard(goal: Goal) {
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        shape = RoundedCornerShape(NexTheme.radius.xl),
        color = Neutral850,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.03f))
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Savings Trend", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Neutral100)
                Text("Last 7 days", style = MaterialTheme.typography.labelSmall, color = Neutral500)
            }
            Spacer(Modifier.height(24.dp))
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
                
                drawPath(Path().apply { addPath(path); lineTo(w, h); lineTo(0f, h); close() }, Brush.verticalGradient(listOf(Primary500.copy(alpha = 0.15f), Color.Transparent)))
                drawPath(path, Primary500, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                
                val lastX = (pts.size - 1) * step
                val lastY = h - pts.last() * h
                drawCircle(Color.White, 5.dp.toPx(), Offset(lastX, lastY))
                drawCircle(Primary500, 3.dp.toPx(), Offset(lastX, lastY))
            }
        }
    }
}

@Composable
private fun ContributionRow(txn: Transaction, isLast: Boolean) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(20.dp)) {
            Box(Modifier.size(10.dp).background(Success400.copy(alpha = 0.2f), CircleShape), contentAlignment = Alignment.Center) {
                Box(Modifier.size(4.dp).background(Success400, CircleShape))
            }
            if (!isLast) Box(Modifier.width(1.dp).height(48.dp).background(Brush.verticalGradient(listOf(Neutral750, Color.Transparent))))
        }
        Spacer(Modifier.width(16.dp))
        Surface(shape = RoundedCornerShape(NexTheme.radius.md), color = Neutral850, border = BorderStroke(0.5.dp, Neutral750), modifier = Modifier.weight(1f)) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(txn.note.ifBlank { "Contribution" }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Neutral100)
                    Text(SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(txn.date)), style = MaterialTheme.typography.labelSmall, color = Neutral500)
                }
                Text("+${txn.amount.formatToBDT()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Success400)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ContributeDialog(goalTitle: String, wallets: List<Wallet>, onDismiss: () -> Unit, onConfirm: (Double, Long) -> Unit) {
    var amount by remember { mutableStateOf("") }
    var selectedWalletId by remember { mutableLongStateOf(wallets.firstOrNull()?.id ?: 0L) }

    BasicAlertDialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.padding(24.dp).fillMaxWidth(), shape = RoundedCornerShape(NexTheme.radius.xl), color = Neutral850) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Contribute", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Neutral100)
                Text(goalTitle, style = MaterialTheme.typography.bodySmall, color = Neutral400)
                Spacer(Modifier.height(24.dp))

                Text(if (amount.isEmpty()) "৳0" else "৳$amount", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = if (amount.isEmpty()) Neutral700 else Success400)
                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(500, 1000, 2000, 5000).forEach { amt ->
                        Surface(onClick = { amount = amt.toString() }, shape = CircleShape, color = Neutral800) {
                            Text("+$amt", Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium, color = Neutral200)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = amount, onValueChange = { if (it.all { c -> c.isDigit() }) amount = it },
                    label = { Text("Amount") }, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(NexTheme.radius.sm),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Primary500, unfocusedBorderColor = Neutral700),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                )
                Spacer(Modifier.height(16.dp))

                Text("From Wallet", style = MaterialTheme.typography.labelMedium, color = Neutral400, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                wallets.forEach { w ->
                    val sel = w.id == selectedWalletId
                    Surface(onClick = { selectedWalletId = w.id }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(NexTheme.radius.xs), color = if (sel) Primary500.copy(alpha = 0.1f) else Neutral800, border = if (sel) BorderStroke(1.dp, Primary500.copy(0.4f)) else null) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(w.name, style = MaterialTheme.typography.bodyMedium, color = Neutral100, modifier = Modifier.weight(1f))
                            Text(w.balance.formatToBDT(), style = MaterialTheme.typography.labelSmall, color = Neutral500)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = { amount.toDoubleOrNull()?.let { onConfirm(it, selectedWalletId) } },
                    Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(NexTheme.radius.sm),
                    colors = ButtonDefaults.buttonColors(containerColor = Primary500), enabled = amount.isNotEmpty()
                ) { Text("Confirm", fontWeight = FontWeight.Bold) }
                TextButton(onClick = onDismiss) { Text("Cancel", color = Neutral500) }
            }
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
