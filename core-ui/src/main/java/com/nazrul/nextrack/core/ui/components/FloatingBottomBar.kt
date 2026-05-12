package com.nazrul.nextrack.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.Neutral100
import com.nazrul.nextrack.core.ui.theme.Neutral400
import com.nazrul.nextrack.core.ui.theme.Neutral800
import com.nazrul.nextrack.core.ui.theme.Neutral900
import com.nazrul.nextrack.core.ui.theme.Neutral950
import com.nazrul.nextrack.core.ui.theme.Primary400
import com.nazrul.nextrack.core.ui.theme.Primary500

@Composable
fun FloatingBottomBar(
    items: List<NavigationItem>,
    currentRoute: String?,
    onItemClick: (String) -> Unit,
    onCenterClick: () -> Unit,
    modifier: Modifier = Modifier,
    centerIcon: ImageVector = Icons.Default.Add,
    @Suppress("UNUSED_PARAMETER") alpha: Float = 1f
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Neutral950.copy(alpha = 0.75f),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
        ) {
            // Subtle top-edge gradient for glass feel
            Box(
                modifier = Modifier.background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = 20f
                    )
                )
            ) {
                Row(
                    modifier = Modifier
                        .height(58.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items.take(2).forEach { item ->
                        DockNavItem(
                            item = item,
                            isSelected = currentRoute == item.route,
                            modifier = Modifier.weight(1f),
                            onClick = { onItemClick(item.route) }
                        )
                    }

                    // Center FAB — smaller, integrated
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 6.dp)
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Primary500, Primary400)
                                )
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onCenterClick
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(centerIcon, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }

                    items.drop(2).forEach { item ->
                        DockNavItem(
                            item = item,
                            isSelected = currentRoute == item.route,
                            modifier = Modifier.weight(1f),
                            onClick = { onItemClick(item.route) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockNavItem(
    item: NavigationItem,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tint by animateColorAsState(
        targetValue = if (isSelected) Neutral100 else Neutral400,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "nav_tint"
    )
    val bgAlpha by animateDpAsState(
        targetValue = if (isSelected) 1.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "nav_bg"
    )

    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(14.dp))
            .then(
                if (isSelected) Modifier.background(
                    Primary500.copy(alpha = 0.12f),
                    RoundedCornerShape(14.dp)
                ) else Modifier
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                item.icon,
                contentDescription = item.label,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(4.dp)
                        .background(Primary500, CircleShape)
                )
            }
        }
    }
}

data class NavigationItem(
    val route: String,
    val icon: ImageVector,
    val label: String
)
