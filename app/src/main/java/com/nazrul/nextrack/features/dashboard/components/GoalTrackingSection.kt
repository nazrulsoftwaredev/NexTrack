package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme
import com.nazrul.nextrack.features.dashboard.formatToBDT
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GoalTrackingSection(
    goals: List<Goal>,
    onViewAll: () -> Unit,
    onGoalClick: (Goal) -> Unit,
    modifier: Modifier = Modifier
) {
    if (goals.isEmpty()) return

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    val pagerState = rememberPagerState(
        pageCount = { goals.size }
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {

        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {

                Text(
                    text = "Savings Goals",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )

                Text(
                    text = "${goals.size} active goals",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }

            TextButton(
                onClick = onViewAll,
                contentPadding = PaddingValues(
                    horizontal = 8.dp,
                    vertical = 2.dp
                ),
                colors = ButtonDefaults.textButtonColors(
                    contentColor = colors.primary
                )
            ) {
                Text(
                    text = "View all",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Pager
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(
                horizontal = spacing.screenPadding
            ),
            pageSpacing = spacing.sm
        ) { page ->

            val goal = goals[page]

            val pageOffset = (
                    (pagerState.currentPage - page) +
                            pagerState.currentPageOffsetFraction
                    ).coerceIn(-1f, 1f)

            val scale = lerp(
                start = 0.96f,
                stop = 1f,
                fraction = 1f - abs(pageOffset)
            )

            val alpha = lerp(
                start = 0.75f,
                stop = 1f,
                fraction = 1f - abs(pageOffset)
            )

            GoalCarouselCard(
                goal = goal,
                onClick = { onGoalClick(goal) },
                modifier = Modifier
                    .scale(scale)
                    .alpha(alpha)
            )
        }

        // Indicators
        if (goals.size > 1) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {

                repeat(goals.size) { index ->

                    val selected = pagerState.currentPage == index

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(5.dp)
                            .width(if (selected) 18.dp else 5.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) {
                                    colors.primary
                                } else {
                                    colors.divider
                                }
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun GoalCarouselCard(
    goal: Goal,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {

    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    val goalColor = Color(goal.color)

    val progress = goal.progress.coerceIn(0f, 1f)

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(
            durationMillis = 900,
            easing = FastOutSlowInEasing
        ),
        label = "goal_progress"
    )

    val remainingAmount =
        goal.targetAmount * (1f - progress)

    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp),
        shape = RoundedCornerShape(NexTheme.radius.lg),
        color = colors.card,
        border = BorderStroke(
            width = 1.dp,
            color = colors.borderSubtle
        ),
        shadowElevation = 0.dp
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {

            // Top Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Column(
                    modifier = Modifier.weight(1f)
                ) {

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
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Flag,
                                contentDescription = null,
                                tint = colors.error.copy(alpha = 0.7f),
                                modifier = Modifier.size(12.dp)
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

                // Progress Circle
                Box(
                    modifier = Modifier.size(68.dp),
                    contentAlignment = Alignment.Center
                ) {

                    CircularProgressIndicator(
                        progress = { animatedProgress },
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

            Spacer(modifier = Modifier.weight(1f))

            // Bottom Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {

                Column {
                    Text(
                        text = "Saved",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                    Text(
                        text = (goal.targetAmount * progress).formatToBDT(),
                        style = MaterialTheme.typography.bodyMedium,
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

                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "Remaining",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                    Text(
                        text = remainingAmount.formatToBDT(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = goalColor
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun GoalCarouselCardPreview() {
    val sampleGoal = Goal(
        id = 1,
        title = "Dream House",
        targetAmount = 5000000.0,
        currentAmount = 1250000.0,
        deadline = System.currentTimeMillis() + 31536000000L, // 1 year from now
        updatedAt = System.currentTimeMillis() - 86400000L, // 1 day ago
        color = 0xFF2196F3.toInt()
    )
    NexTrackTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            GoalCarouselCard(goal = sampleGoal, onClick = {})
        }
    }
}
