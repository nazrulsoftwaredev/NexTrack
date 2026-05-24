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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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

private val BalanceAnimSpec = spring<Float>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessLow
)

private val FadeTransition: ContentTransform =
    fadeIn(animationSpec = spring()) togetherWith fadeOut(animationSpec = spring())

@Composable
fun HeroBalanceCard(
    state: HeroBalanceUiState,
    onToggleVisibility: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    // Cache gradient brushes to prevent graphics allocation overhead during animations
    val cardBackgroundGradient = remember(colors.primary, colors.primaryVariant) {
        Brush.linearGradient(
            colors = listOf(
                colors.primary,
                colors.primaryVariant,
                colors.primary.copy(alpha = GRADIENT_ALPHA_MODIFIER)
            )
        )
    }

    val internalGlowGradient = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = GLOW_ALPHA_START),
                Color.Transparent
            )
        )
    }

    // Single-pass direct entrance progress tracking
    val entranceProgress by animateFloatAsState(
        targetValue = TARGET_ANIMATION_VALUE,
        animationSpec = BalanceAnimSpec,
        label = "hero_balance_entrance_anim"
    )

    val calculatedBalance = remember(state.totalBalance, entranceProgress) {
        state.totalBalance * entranceProgress
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenPadding)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(NexTheme.radius.xl),
        color = Color.Transparent,
        border = BorderStroke(BORDER_THICKNESS_DP.dp, Color.White.copy(alpha = BORDER_ALPHA))
    ) {
        Box(modifier = Modifier.background(brush = cardBackgroundGradient)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(GLOW_HEIGHT_BOUNDS_DP.dp)
                    .background(brush = internalGlowGradient)
            )

            Column(modifier = Modifier.padding(spacing.cardPadding)) {
                HeroHeader(
                    isVisible = state.isVisible,
                    onToggleVisibility = onToggleVisibility
                )

                Spacer(Modifier.height(spacing.sm))

                BalanceSection(
                    balance = calculatedBalance,
                    isVisible = state.isVisible
                )

                Spacer(Modifier.height(spacing.sm))

                MonthlyTrend(
                    netMonthly = state.netMonthly,
                    savingsRate = state.savingsRate,
                    isPositive = state.isPositive
                )

                Spacer(Modifier.height(spacing.lg))

                HorizontalDivider(
                    color = Color.White.copy(alpha = DIVIDER_ALPHA),
                    thickness = DIVIDER_THICKNESS_DP.dp
                )

                Spacer(Modifier.height(spacing.md))

                StatsRow(
                    monthlyIncome = state.monthlyIncome,
                    monthlyExpense = state.monthlyExpense,
                    isVisible = state.isVisible
                )
            }
        }
    }
}

@Composable
private fun HeroHeader(
    isVisible: Boolean,
    onToggleVisibility: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Total Net Worth",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White.copy(alpha = TEXT_ALPHA_SECONDARY)
        )

        IconButton(onClick = onToggleVisibility) {
            Icon(
                imageVector = if (isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                contentDescription = "Toggle visibility states",
                tint = Color.White.copy(alpha = ICON_ALPHA_SECONDARY)
            )
        }
    }
}

@Composable
private fun BalanceSection(
    balance: Double,
    isVisible: Boolean
) {
    AnimatedContent(
        targetState = isVisible,
        transitionSpec = { FadeTransition },
        label = "hero_balance_crossfade",
        modifier = Modifier.fillMaxWidth()
    ) { visible ->
        Text(
            text = if (visible) balance.formatToBDT() else OBFUSCATED_CURRENCY_STRING,
            style = MaterialTheme.typography.displayMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun MonthlyTrend(
    netMonthly: Double,
    savingsRate: Float,
    isPositive: Boolean
) {
    val trendText = remember(netMonthly, isPositive) {
        if (isPositive) "↑ +${netMonthly.formatToBDT()}" else "↓ ${netMonthly.formatToBDT()}"
    }

    val savingsText = remember(savingsRate) {
        "${(savingsRate * PERCENTAGE_CONVERSION_MULTIPLIER).roundToInt()}% saved"
    }

    val trendColor = remember(isPositive) {
        if (isPositive) Color(COLOR_HEX_TREND_POSITIVE) else Color(COLOR_HEX_TREND_NEGATIVE)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TREND_ROW_GAP_DP.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = trendText,
                color = trendColor,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = " this month",
                color = Color.White.copy(alpha = TEXT_ALPHA_TERTIARY),
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(Modifier.weight(1f))

        Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = CHIP_BACKGROUND_ALPHA),
            border = BorderStroke(BORDER_THICKNESS_DP.dp, Color.White.copy(alpha = BORDER_ALPHA))
        ) {
            Text(
                text = savingsText,
                modifier = Modifier.padding(horizontal = CHIP_PAD_HORZ_DP.dp, vertical = CHIP_PAD_VERT_DP.dp),
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.labelSmall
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(NexTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FlowStat(
            label = "Income",
            amount = monthlyIncome,
            icon = Icons.Rounded.ArrowDownward,
            isVisible = isVisible,
            modifier = Modifier.weight(1f)
        )

        Box(
            modifier = Modifier
                .width(DIVIDER_THICKNESS_DP.dp)
                .height(STATS_SEPARATOR_HEIGHT_DP.dp)
                .background(Color.White.copy(alpha = DIVIDER_ALPHA))
        )

        FlowStat(
            label = "Expense",
            amount = monthlyExpense,
            icon = Icons.Rounded.ArrowUpward,
            isVisible = isVisible,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun FlowStat(
    label: String,
    amount: Double,
    icon: ImageVector,
    isVisible: Boolean,
    modifier: Modifier = Modifier
) {
    val formattedAmount = remember(amount, isVisible) {
        if (isVisible) amount.formatToBDT() else OBFUSCATED_STAT_STRING
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(ICON_CONTAINER_SIZE_DP.dp)
                .background(Color.White.copy(alpha = CHIP_BACKGROUND_ALPHA), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(ICON_SIZE_DP.dp)
            )
        }

        Spacer(Modifier.width(STATS_CONTENT_GAP_DP.dp))

        Column(verticalArrangement = Arrangement.Center) {
            Text(
                text = label,
                color = Color.White.copy(alpha = TEXT_ALPHA_SECONDARY),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formattedAmount,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


// Global constant specifications optimized for execution consistency
private const val TARGET_ANIMATION_VALUE = 1f
private const val PERCENTAGE_CONVERSION_MULTIPLIER = 100

private const val BORDER_THICKNESS_DP = 1
private const val DIVIDER_THICKNESS_DP = 1
private const val GLOW_HEIGHT_BOUNDS_DP = 140
private const val STATS_SEPARATOR_HEIGHT_DP = 24
private const val ICON_CONTAINER_SIZE_DP = 32
private const val ICON_SIZE_DP = 16
private const val TREND_ROW_GAP_DP = 8
private const val STATS_CONTENT_GAP_DP = 8
private const val CHIP_PAD_HORZ_DP = 12
private const val CHIP_PAD_VERT_DP = 4

private const val GRADIENT_ALPHA_MODIFIER = 0.8f
private const val GLOW_ALPHA_START = 0.08f
private const val BORDER_ALPHA = 0.15f
private const val DIVIDER_ALPHA = 0.15f
private const val CHIP_BACKGROUND_ALPHA = 0.12f

private const val TEXT_ALPHA_SECONDARY = 0.8f
private const val TEXT_ALPHA_TERTIARY = 0.7f
private const val ICON_ALPHA_SECONDARY = 0.6f

private const val COLOR_HEX_TREND_POSITIVE = 0xFF4CAF50
private const val COLOR_HEX_TREND_NEGATIVE = 0xFFFF5252

private const val OBFUSCATED_CURRENCY_STRING = "৳ ****"
private const val OBFUSCATED_STAT_STRING = "****"
