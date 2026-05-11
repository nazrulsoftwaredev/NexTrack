package com.nazrul.nextrack.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.Neutral400
import com.nazrul.nextrack.core.ui.theme.Neutral850
import com.nazrul.nextrack.core.ui.theme.Primary500

@Composable
fun FloatingBottomBar(
    items: List<NavigationItem>,
    currentRoute: String?,
    onItemClick: (String) -> Unit,
    onCenterClick: () -> Unit,
    modifier: Modifier = Modifier,
    alpha: Float = 1f // Added alpha parameter
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 18.dp)
            .graphicsLayer { this.alpha = alpha }, // Apply alpha
        contentAlignment = Alignment.Center
    ) {
        // Floating pill container
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = Neutral850.copy(alpha = 0.82f),
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
        ) {
            Row(
                modifier = Modifier
                    .height(74.dp) // Fixed at 74dp
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // First 2 nav items
                items.take(2).forEach { item ->
                    NavItem(item, currentRoute == item.route, Modifier.weight(1f)) { onItemClick(item.route) }
                }

                // Center Quick Add button
                Box(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .size(60.dp) // Reduced to 60dp
                        .clip(CircleShape)
                        .background(Primary500)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onCenterClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(28.dp))
                }

                // Last 2 nav items
                items.drop(2).forEach { item ->
                    NavItem(item, currentRoute == item.route, Modifier.weight(1f)) { onItemClick(item.route) }
                }
            }
        }
    }
}

@Composable
private fun NavItem(
    item: NavigationItem,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tint by animateColorAsState(
        targetValue = if (isSelected) Primary500 else Neutral400,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "nav_tint"
    )
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(item.icon, item.label, tint = tint, modifier = Modifier.size(24.dp))
    }
}

data class NavigationItem(
    val route: String,
    val icon: ImageVector,
    val label: String
)
