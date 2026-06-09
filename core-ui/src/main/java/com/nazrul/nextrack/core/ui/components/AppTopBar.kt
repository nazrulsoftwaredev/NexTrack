package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.nazrul.nextrack.core.ui.theme.NexTheme

@Composable
fun AppTopBar(
    title: String,
    subtitle: String? = null,
    navigationIcon: @Composable (() -> Unit)? = null,
    actions: @Composable (RowScope.() -> Unit) = {},
    onProfileClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    userInitials: String = "U",
    userPhotoUrl: String? = null,
    containerColor: Color = Color.Transparent,
    contentColor: Color = NexTheme.colors.textPrimary,
    forceShowProfile: Boolean = false
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Surface(
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .padding(top = spacing.sm)
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.xs)
                .heightIn(min = spacing.appBarHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Main content area
            Box(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (navigationIcon != null) {
                        navigationIcon()
                        Spacer(Modifier.width(12.dp))
                    }
                    Column {
                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textMuted
                            )
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = contentColor
                        )
                    }
                }
            }

            // Action buttons
            actions()
            if ((navigationIcon == null || forceShowProfile)) {
                ProfileAvatar(initials = userInitials, photoUrl = userPhotoUrl, onClick = onProfileClick)
            }
        }
    }
}

@Composable
fun ProfileAvatar(initials: String = "U", photoUrl: String? = null, onClick: () -> Unit) {
    val colors = NexTheme.colors

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = colors.surface,
        modifier = Modifier.size(36.dp)
    ) {
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = "Profile",
                modifier = Modifier.size(36.dp).clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text(
                    initials,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textMuted
                )
            }
        }
    }
}
