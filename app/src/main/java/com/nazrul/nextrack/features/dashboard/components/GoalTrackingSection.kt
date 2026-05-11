package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GoalTrackingSection(goals: List<Goal>, onViewAll: () -> Unit, onGoalClick: (Goal) -> Unit) {
    val pagerState = rememberPagerState(pageCount = { goals.size })

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Savings Goals",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Neutral100
                )
                Text(
                    text = "${goals.size} active targets",
                    style = MaterialTheme.typography.labelMedium,
                    color = Neutral500
                )
            }
            TextButton(
                onClick = onViewAll,
                colors = ButtonDefaults.textButtonColors(contentColor = Primary400)
            ) {
                Text("View all", fontWeight = FontWeight.Bold)
            }
        }

        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 24.dp),
            pageSpacing = 16.dp
        ) { page ->
            val goal = goals[page]
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
            val scale = lerp(0.95f, 1f, 1f - abs(pageOffset))
            val alpha = lerp(0.7f, 1f, 1f - abs(pageOffset))
            GoalCarouselCard(
                goal = goal,
                onClick = { onGoalClick(goal) },
                modifier = Modifier
                    .scale(scale)
                    .alpha(alpha)
            )
        }

        // Animated Page Indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(goals.size) { i ->
                val selected = pagerState.currentPage == i
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .height(4.dp)
                        .width(if (selected) 20.dp else 4.dp)
                        .clip(CircleShape)
                        .background(if (selected) Primary500 else Neutral700)
                )
            }
        }
    }
}

@Composable
fun GoalCarouselCard(goal: Goal, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val goalColor = Color(goal.color)
    val animatedProgress by animateFloatAsState(
        targetValue = goal.progress,
        animationSpec = tween(1000, easing = FastOutSlowInEasing),
        label = "goal_progress"
    )

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp), // Increased height for better hierarchy
        shape = RoundedCornerShape(NexTheme.radius.xl),
        color = Neutral850,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Box(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    listOf(goalColor.copy(alpha = 0.08f), Color.Transparent)
                )
            )
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = CircleShape,
                            color = goalColor.copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Flag, null, tint = goalColor, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Target Goal",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = goalColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = goal.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Neutral100,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Target ${goal.targetAmount.formatToBDT()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Neutral500
                        )
                    }

                    // Thicker Progress Ring with Glow effect
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(72.dp) // Larger size
                    ) {
                        CircularProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier.fillMaxSize(),
                            color = goalColor,
                            trackColor = goalColor.copy(alpha = 0.1f),
                            strokeWidth = 8.dp, // Thicker stroke
                            strokeCap = StrokeCap.Round
                        )
                        Text(
                            text = "${(goal.progress * 100).toInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Neutral100
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp) // Thicker linear indicator
                            .clip(CircleShape),
                        color = goalColor,
                        trackColor = goalColor.copy(alpha = 0.1f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Remaining",
                            style = MaterialTheme.typography.labelSmall,
                            color = Neutral500
                        )
                        Text(
                            text = (goal.targetAmount * (1f - goal.progress)).formatToBDT(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = goalColor
                        )
                    }
                }
            }
        }
    }
}
