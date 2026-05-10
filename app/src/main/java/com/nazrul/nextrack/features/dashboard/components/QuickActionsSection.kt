package com.nazrul.nextrack.features.dashboard.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.*
import androidx.compose.material3.ripple
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.Primary
import com.nazrul.nextrack.core.ui.theme.Success
import com.nazrul.nextrack.core.ui.theme.Warning

private data class QuickActionUi(
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val action: String
)

@Composable
fun QuickActionsSection(
    onActionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {

    val actions = remember {
        listOf(
            QuickActionUi(
                label = "Income",
                icon = Icons.Rounded.Add,
                color = Success,
                action = "income"
            ),
            QuickActionUi(
                label = "Expense",
                icon = Icons.Rounded.Remove,
                color = Warning,
                action = "expense"
            ),
            QuickActionUi(
                label = "Due",
                icon = Icons.Rounded.Flag,
                color = Primary,
                action = "due"
            ),
            QuickActionUi(
                label = "Transfer",
                icon = Icons.AutoMirrored.Rounded.CompareArrows,
                color = Color(0xFF8B5CF6),
                action = "transfer"
            )
        )
    }

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(horizontal = 20.dp)
    ) {

        items(actions) { action ->

            QuickActionButton(
                label = action.label,
                icon = action.icon,
                color = action.color,
                onClick = {
                    onActionClick(action.action)
                }
            )
        }
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit
) {

    var pressed by remember {
        mutableStateOf(false)
    }

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(),
        label = "scale_anim"
    )

    val animatedContainer by animateColorAsState(
        targetValue = color.copy(
            alpha = if (pressed) 0.18f else 0.12f
        ),
        label = "bg_anim"
    )

    Surface(
        modifier = Modifier
            .width(92.dp)
            .scale(scale)
            .clickable(
                interactionSource = remember {
                    MutableInteractionSource()
                },
                indication = ripple(),
                onClick = {
                    pressed = true
                    onClick()
                    pressed = false
                }
            ),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
        tonalElevation = 0.dp
    ) {

        Column(
            modifier = Modifier.padding(
                horizontal = 14.dp,
                vertical = 18.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            // ICON CONTAINER
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                animatedContainer,
                                color.copy(alpha = 0.08f)
                            )
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {

                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = color,
                    modifier = Modifier.size(24.dp)
                )
            }

            // LABEL
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}