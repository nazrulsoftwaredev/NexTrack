package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlin.math.roundToInt

// -------------------------
// UI STATE (PRODUCTION PATTERN)
// -------------------------
@Immutable
data class HeroBalanceUiState(
    val totalBalance: Double,
    val netMonthly: Double,
    val savingsRate: Float,
    val monthlyIncome: Double,
    val monthlyExpense: Double,
    val isVisible: Boolean
) {
    val isPositive: Boolean get() = netMonthly >= 0
}

// -------------------------
// ANIMATION SPECS
// -------------------------
private val BalanceAnim = spring<Float>(
    dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow
)

private val FadeTransition: ContentTransform =
    fadeIn(animationSpec = spring()) togetherWith fadeOut(animationSpec = spring())

// -------------------------
// ROOT COMPONENT
// -------------------------
@Composable
fun HeroBalanceCard(
    state: HeroBalanceUiState,
    onToggleVisibility: () -> Unit,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    var startAnim by rememberSaveable { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) { startAnim = 1f }

    val progress by animateFloatAsState(
        targetValue = startAnim, animationSpec = BalanceAnim, label = "balance_anim"
    )

    val animatedBalance = state.totalBalance * progress

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenPadding)
            .clickable { onClick() },
        shape = RoundedCornerShape(NexTheme.radius.xl),
        color = Color.Transparent, // Using gradient background instead
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
    ) {
        Box(
            modifier = Modifier.background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            colors.primary, colors.primaryVariant, colors.primary.copy(alpha = 0.8f)
                        )
                    )
                )
        ) {
            // Subtle glow effect
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.08f), Color.Transparent
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier.padding(spacing.cardPadding)
            ) {

                HeroHeader(
                    isVisible = state.isVisible, onToggleVisibility = onToggleVisibility
                )

                Spacer(Modifier.height(spacing.sm))

                BalanceSection(
                    balance = animatedBalance, isVisible = state.isVisible
                )

                Spacer(Modifier.height(spacing.sm))

                MonthlyTrend(state)

                Spacer(Modifier.height(spacing.lg))

                Divider(color = Color.White.copy(alpha = 0.15f), thickness = 0.5.dp)

                Spacer(Modifier.height(spacing.md))

                StatsRow(state)
            }
        }
    }
}

// -------------------------
// HEADER
// -------------------------
@Composable
private fun HeroHeader(
    isVisible: Boolean, onToggleVisibility: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Total Net Worth",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White.copy(alpha = 0.8f)
        )

        IconButton(onClick = onToggleVisibility) {
            Icon(
                imageVector = if (isVisible) Icons.Rounded.Visibility
                else Icons.Rounded.VisibilityOff,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.6f)
            )
        }
    }
}

// -------------------------
// BALANCE
// -------------------------
@Composable
private fun BalanceSection(
    balance: Double, isVisible: Boolean
) {
    AnimatedContent(
        targetState = isVisible, transitionSpec = { FadeTransition }, label = "balance"
    ) { visible ->

        Text(
            text = if (visible) balance.formatToBDT() else "৳ **********",
            style = MaterialTheme.typography.displayLarge,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }
}

// -------------------------
// TREND
// -------------------------
@Composable
private fun MonthlyTrend(state: HeroBalanceUiState) {
    val trendText = remember(state.netMonthly) {
        if (state.isPositive) "↑ +${state.netMonthly.formatToBDT()}"
        else "↓ ${state.netMonthly.formatToBDT()}"
    }

    val savingsText = remember(state.savingsRate) {
        "${(state.savingsRate * 100).roundToInt()}% saved"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                trendText,
                color = if (state.isPositive) Color(0xFF4CAF50) else Color(0xFFFF5252),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                " this month",
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(Modifier.weight(1f))

        Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
        ) {
            Text(
                savingsText,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

// -------------------------
// STATS ROW
// -------------------------
@Composable
private fun StatsRow(state: HeroBalanceUiState) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FlowStat(
            "Income",
            state.monthlyIncome,
            Icons.Rounded.ArrowDownward,
            state.isVisible,
            modifier = Modifier.weight(1f)
        )

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(24.dp)
                .background(Color.White.copy(alpha = 0.15f))
        )

        FlowStat(
            "Expense",
            state.monthlyExpense,
            Icons.Rounded.ArrowUpward,
            state.isVisible,
            modifier = Modifier.weight(1f)
        )
    }
}

// -------------------------
// FLOW STAT (OPTIMIZED)
// -------------------------
@Composable
private fun FlowStat(
    label: String,
    amount: Double,
    icon: ImageVector,
    isVisible: Boolean,
    modifier: Modifier = Modifier
) {
    val formatted = remember(amount, isVisible) {
        if (isVisible) amount.formatToBDT() else "****"
    }

    Row(
        modifier = modifier, verticalAlignment = Alignment.CenterVertically
    ) {

        Box(
            Modifier
                .size(32.dp)
                .background(Color.White.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon, null, tint = Color.White, modifier = Modifier.size(16.dp)
            )
        }

        Spacer(Modifier.width(8.dp))

        Column(verticalArrangement = Arrangement.Center) {
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.6f),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatted,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
