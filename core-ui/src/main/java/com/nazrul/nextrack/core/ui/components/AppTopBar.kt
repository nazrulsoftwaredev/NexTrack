package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.Neutral100
import com.nazrul.nextrack.core.ui.theme.Neutral500

/**
 * Unified top bar for all screens.
 * - Dashboard: greeting + subtitle + avatar
 * - Other screens: title + optional subtitle + avatar
 * - Consistent 20dp horizontal padding on all screens
 */
@Composable
fun AppTopBar(
    title: String,
    subtitle: String? = null,
    navigationIcon: @Composable (() -> Unit)? = null,
    actions: @Composable (RowScope.() -> Unit) = {},
    onProfileClick: () -> Unit = {},
    userInitials: String = "U",
    containerColor: Color = Color.Transparent,
    contentColor: Color = Neutral100,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .padding(top = 16.dp) // Match SmartHeader pacing
                .padding(horizontal = 24.dp, vertical = 8.dp), // Match SmartHeader padding
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (navigationIcon != null) {
                    navigationIcon()
                    Spacer(Modifier.width(12.dp))
                }

                Column {
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium, // Match SmartHeader
                            color = if (contentColor == Neutral100) Neutral500 else contentColor.copy(alpha = 0.7f) // Match SmartHeader color
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineLarge, // Match SmartHeader
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                actions()
                if (navigationIcon == null) {
                    ProfileAvatar(initials = userInitials, onClick = onProfileClick)
                }
            }
        }
    }
}

@Composable
fun ProfileAvatar(initials: String = "U", onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.03f),
        modifier = Modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                initials,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Neutral500
            )
        }
    }
}
