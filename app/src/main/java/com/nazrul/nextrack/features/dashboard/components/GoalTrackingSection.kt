package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.*
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.nazrul.nextrack.core.domain.model.Goal
import com.nazrul.nextrack.core.ui.theme.Primary
import com.nazrul.nextrack.features.dashboard.formatToBDT
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GoalTrackingSection(
    goals: List<Goal>,
    onViewAll: () -> Unit,
    onGoalClick: (Goal) -> Unit,
) {

    val pagerState = rememberPagerState(
        pageCount = { goals.size }
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {

        // HEADER
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Column {

                Text(
                    text = "Goals",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Track your financial progress",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            TextButton(
                onClick = onViewAll
            ) {

                Text(
                    text = "View all",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // PAGER
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 20.dp),
            pageSpacing = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->

            val goal = goals[page]

            val pageOffset = (
                    (pagerState.currentPage - page) +
                            pagerState.currentPageOffsetFraction
                    ).coerceIn(-1f, 1f)

            val scale = lerp(
                start = 0.92f,
                stop = 1f,
                fraction = 1f - abs(pageOffset)
            )

            val alpha = lerp(
                start = 0.55f,
                stop = 1f,
                fraction = 1f - abs(pageOffset)
            )

            GoalCarouselCard(
                goal = goal,
                onClick = {
                    onGoalClick(goal)
                },
                modifier = Modifier
                    .scale(scale)
                    .alpha(alpha)
            )
        }

        // INDICATOR
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {

            repeat(goals.size) { index ->

                val selected = pagerState.currentPage == index

                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(6.dp)
                        .width(
                            if (selected) 26.dp else 6.dp
                        )
                        .clip(CircleShape)
                        .background(
                            if (selected) {
                                Primary
                            } else {
                                Primary.copy(alpha = 0.16f)
                            }
                        )
                )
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

    val goalColor = Color(goal.color)

    val animatedProgress by animateFloatAsState(
        targetValue = goal.progress,
        animationSpec = tween(
            durationMillis = 900,
            easing = FastOutSlowInEasing
        ),
        label = "goal_progress"
    )

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .height(190.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(34.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
        ),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = 2.dp
        )
    ) {

        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            goalColor.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    )
                )
        ) {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {

                // TOP
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = goalColor.copy(alpha = 0.12f)
                        ) {

                            Row(
                                modifier = Modifier.padding(
                                    horizontal = 10.dp,
                                    vertical = 6.dp
                                ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {

                                Icon(
                                    imageVector = Icons.Rounded.Flag,
                                    contentDescription = null,
                                    tint = goalColor,
                                    modifier = Modifier.size(14.dp)
                                )

                                Spacer(modifier = Modifier.width(6.dp))

                                Text(
                                    text = "Financial Goal",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = goalColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = goal.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Target ${goal.targetAmount.formatToBDT()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    // PROGRESS
                    Box(
                        contentAlignment = Alignment.Center
                    ) {

                        CircularProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier.size(72.dp),
                            color = goalColor,
                            trackColor = goalColor.copy(alpha = 0.12f),
                            strokeWidth = 7.dp,
                            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                        )

                        Text(
                            text = "${(goal.progress * 100).toInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // BOTTOM
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = goalColor,
                        trackColor = goalColor.copy(alpha = 0.10f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {

                        Text(
                            text = "Remaining",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text(
                            text = (
                                    goal.targetAmount *
                                            (1f - goal.progress)
                                    ).formatToBDT(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = goalColor
                        )
                    }
                }
            }
        }
    }
}