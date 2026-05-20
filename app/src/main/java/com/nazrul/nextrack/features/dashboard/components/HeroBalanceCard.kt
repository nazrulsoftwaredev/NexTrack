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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlin.math.roundToInt


private val BalanceAnimationSpec = spring<Float>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessLow
)

private val VisibilityTransition: ContentTransform =
    fadeIn(animationSpec = spring()) togetherWith
            fadeOut(animationSpec = spring())

@Immutable
private data class HeroCardUiState(
    val totalBalance: Double,
    val netMonthly: Double,
    val savingsRate: Float,
    val monthlyIncome: Double,
    val monthlyExpense: Double,
    val isVisible: Boolean,
    val isPositive: Boolean
)

@Composable
fun HeroBalanceCard(
    totalBalance: Double,
    netMonthly: Double,
    savingsRate: Float,
    isVisible: Boolean,
    onToggleVisibility: () -> Unit,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    monthlyIncome: Double = 0.0,
    monthlyExpense: Double = 0.0
) {

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val cardShape = RoundedCornerShape(NexTheme.radius.xl)

    /**
     * Stable UI state
     * Prevents unnecessary recomposition chains
     */
    val uiState = remember(
        totalBalance,
        netMonthly,
        savingsRate,
        monthlyIncome,
        monthlyExpense,
        isVisible
    ) {
        HeroCardUiState(
            totalBalance = totalBalance,
            netMonthly = netMonthly,
            savingsRate = savingsRate,
            monthlyIncome = monthlyIncome,
            monthlyExpense = monthlyExpense,
            isVisible = isVisible,
            isPositive = netMonthly >= 0
        )
    }

    /**
     * One-time entrance animation
     */
    var animationTrigger by rememberSaveable {
        mutableFloatStateOf(0f)
    }

    LaunchedEffect(Unit) {
        animationTrigger = 1f
    }

    val animatedProgress by animateFloatAsState(
        targetValue = animationTrigger,
        animationSpec = BalanceAnimationSpec,
        label = "balance_progress"
    )

    /**
     * Derived values
     */
    val displayBalance = remember(
        uiState.totalBalance,
        animatedProgress
    ) {
        uiState.totalBalance * animatedProgress
    }

    val trendColor = remember(uiState.isPositive, colors) {
        if (uiState.isPositive) colors.success else colors.error
    }

    /**
     * Expensive brushes remembered
     */
    val backgroundBrush = remember(colors) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF1E3A8A).copy(alpha = 0.14f),
                colors.surface.copy(alpha = 0.85f),
                colors.card.copy(alpha = 0.95f)
            )
        )
    }

    val glowBrush = remember(colors.primary) {
        Brush.radialGradient(
            colors = listOf(
                colors.primary.copy(alpha = 0.12f),
                Color.Transparent
            )
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenPadding)
            .clickable { onClick() },
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = colors.borderSubtle
        )
    ) {

        Box(
            modifier = Modifier.background(backgroundBrush)
        ) {

            GlowOrb(glowBrush)

            Column(
                modifier = Modifier.padding(spacing.cardPadding)
            ) {

                HeroHeader(
                    isVisible = uiState.isVisible,
                    onToggleVisibility = onToggleVisibility
                )

                Spacer(Modifier.height(spacing.sm))

                BalanceSection(
                    isVisible = uiState.isVisible,
                    balance = displayBalance
                )

                Spacer(Modifier.height(spacing.sm))

                MonthlyTrend(
                    isPositive = uiState.isPositive,
                    netMonthly = uiState.netMonthly,
                    savingsRate = uiState.savingsRate,
                    trendColor = trendColor
                )

                Spacer(Modifier.height(spacing.lg))

                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.08f),
                    thickness = 0.5.dp
                )

                Spacer(Modifier.height(spacing.md))

                StatsRow(
                    monthlyIncome = uiState.monthlyIncome,
                    monthlyExpense = uiState.monthlyExpense,
                    isVisible = uiState.isVisible
                )
            }
        }
    }
}

@Composable
private fun GlowOrb(
    glowBrush: Brush
) {
    Box(
        modifier = Modifier
            .offset(x = 30.dp, y = (-20).dp)
            .size(160.dp)
            .clip(CircleShape)
            .background(glowBrush)
    )
}

@Composable
private fun HeroHeader(
    isVisible: Boolean,
    onToggleVisibility: () -> Unit
) {

    val colors = NexTheme.colors

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {

        Text(
            text = "Total Net Worth",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textSecondary
        )

        IconButton(
            onClick = onToggleVisibility,
            modifier = Modifier.size(28.dp)
        ) {

            Icon(
                imageVector = if (isVisible) {
                    Icons.Rounded.Visibility
                } else {
                    Icons.Rounded.VisibilityOff
                },
                contentDescription = "Toggle visibility",
                tint = colors.textMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun BalanceSection(
    isVisible: Boolean,
    balance: Double
) {

    val colors = NexTheme.colors

    AnimatedContent(
        targetState = isVisible,
        transitionSpec = { VisibilityTransition },
        label = "balance_visibility"
    ) { visible ->

        Text(
            text = if (visible) {
                balance.formatToBDT()
            } else {
                "৳ ••••••"
            },
            style = MaterialTheme.typography.displayLarge,
            color = colors.textPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun MonthlyTrend(
    isPositive: Boolean,
    netMonthly: Double,
    savingsRate: Float,
    trendColor: Color
) {

    val colors = NexTheme.colors

    val trendText = remember(isPositive, netMonthly) {
        if (isPositive) {
            "↑ +${netMonthly.formatToBDT()}"
        } else {
            "↓ ${netMonthly.formatToBDT()}"
        }
    }

    val savingsText = remember(savingsRate) {
        "${(savingsRate * 100).roundToInt()}% saved"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {

        Text(
            text = trendText,
            style = MaterialTheme.typography.labelLarge,
            color = trendColor,
            fontWeight = FontWeight.SemiBold
        )

        Text(
            text = " this month",
            style = MaterialTheme.typography.labelLarge,
            color = colors.textMuted
        )

        Spacer(Modifier.weight(1f))

        Surface(
            shape = CircleShape,
            color = trendColor.copy(alpha = 0.10f),
            border = BorderStroke(
                width = 0.5.dp,
                color = trendColor.copy(alpha = 0.20f)
            )
        ) {

            Text(
                text = savingsText,
                modifier = Modifier.padding(
                    horizontal = 10.dp,
                    vertical = 4.dp
                ),
                style = MaterialTheme.typography.labelSmall,
                color = trendColor,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun StatsRow(
    monthlyIncome: Double,
    monthlyExpense: Double,
    isVisible: Boolean
) {

    val colors = NexTheme.colors

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {

        FlowStat(
            label = "Income",
            amount = monthlyIncome,
            icon = Icons.Rounded.ArrowDownward,
            color = colors.success,
            isVisible = isVisible
        )

        FlowStat(
            label = "Expense",
            amount = monthlyExpense,
            icon = Icons.Rounded.ArrowUpward,
            color = colors.error,
            isVisible = isVisible
        )
    }
}

@Stable
@Composable
private fun FlowStat(
    label: String,
    amount: Double,
    icon: ImageVector,
    color: Color,
    isVisible: Boolean
) {

    val colors = NexTheme.colors

    /**
     * Prevent formatting on every recomposition
     */
    val formattedAmount = remember(amount, isVisible) {
        if (isVisible) amount.formatToBDT() else "••••"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {

        Box(
            modifier = Modifier
                .size(28.dp)
                .background(
                    color = color.copy(alpha = 0.10f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {

            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
        }

        Spacer(Modifier.width(8.dp))

        Column {

            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted
            )

            Text(
                text = formattedAmount,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}