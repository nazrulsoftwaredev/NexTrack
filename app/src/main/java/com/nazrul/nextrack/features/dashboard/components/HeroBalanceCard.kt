package com.nazrul.nextrack.features.dashboard.component
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlin.math.roundToInt

@Composable
fun HeroBalanceCard(
    totalBalance: Double,
    netMonthly: Double,
    savingsRate: Float,
    isVisible: Boolean,
    onToggleVisibility: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = NexTheme.spacing
    val colors = NexTheme.colors

    val isPositive = netMonthly >= 0
    val highlightTint = if (isPositive) colors.success else colors.error
    val balanceAccent = animateColorAsState(
        targetValue = if (isPositive) colors.primary else colors.warning,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "balance_accent"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenPadding),
        shape = RoundedCornerShape(NexTheme.radius.xl),
        color = colors.surface.copy(alpha = 0.62f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            colors.primary.copy(alpha = 0.22f),
                            colors.accent.copy(alpha = 0.10f),
                            colors.surface.copy(alpha = 0.96f)
                        )
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(140.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                colors.primary.copy(alpha = 0.18f),
                                Color.Transparent
                            )
                        )
                    )
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                colors.accent.copy(alpha = 0.10f),
                                Color.Transparent
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier.padding(horizontal = spacing.cardPadding, vertical = spacing.xl),
                verticalArrangement = Arrangement.spacedBy(spacing.lg)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Total Balance",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary.copy(alpha = 0.92f),
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Net worth overview",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted.copy(alpha = 0.8f)
                        )
                    }
                    IconButton(
                        onClick = onToggleVisibility,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = if (isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = colors.textMuted.copy(alpha = 0.72f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                AnimatedContent(
                    targetState = isVisible,
                    label = "balance_reveal"
                ) { visible ->
                    Text(
                        text = if (visible) totalBalance.formatToBDT() else "••••••••",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 44.sp,
                            lineHeight = 48.sp,
                            letterSpacing = (-0.4).sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isPositive) "↑ +${netMonthly.formatToBDT()} this month" else "↓ ${netMonthly.formatToBDT()} this month",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            color = balanceAccent.value
                        )

                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.03f),
                            border = BorderStroke(1.dp, highlightTint.copy(alpha = 0.20f))
                        ) {
                            Text(
                                text = "${(savingsRate * 100).roundToInt()}% saved",
                                modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.xs + 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = highlightTint
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.primary.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.12f))
                        ) {
                            Text(
                                text = "Monthly analytics",
                                modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.xs + 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            text = "Balanced through a clean 8dp system",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted.copy(alpha = 0.72f)
                        )
                    }
                }
            }
        }
    }
}
