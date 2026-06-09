package com.nazrul.nextrack.core.ui.components.items

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WorkItem(
    title: String,
    category: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.BusinessCenter,
    accentColor: Color = NexTheme.colors.primary,
    status: String? = null,
    date: String? = null,
    onLongClick: (() -> Unit)? = null,
    id: Long? = null,
    location: String? = null,
    progress: Int = 0,
    isFullyPaid: Boolean = false
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    val statusInfo = remember(status, progress, isFullyPaid) {
        when {
            status == "In Progress" && progress >= 100 && !isFullyPaid -> StatusStyle(colors.warning, "Payment Pending")
            status == "Completed" -> StatusStyle(colors.success, "Done")
            status == "In Progress" -> StatusStyle(colors.primary, "Active")
            status == "Confirmed" -> StatusStyle(Color(0xFF4ECDC4), "Confirmed")
            status == "Pending" -> StatusStyle(colors.warning, "Pending")
            status == "Cancelled" -> StatusStyle(colors.error, "Cancelled")
            else -> null
        }
    }

    val backgroundColor = statusInfo?.color?.copy(alpha = 0.1f) ?: colors.card

    val displayTitle = remember(title, location) {
        if (!location.isNullOrBlank()) "$title — ${location.trim()}" else title
    }

    val subtitle = remember(id, category, date, title) {
        val parts = mutableListOf<String>()
        if (id != null) {
            parts.add("#$id")
        }
        val cleanCategory = category.trim()
        val cleanTitle = title.trim()
        if (cleanCategory.isNotEmpty() && !cleanCategory.equals(cleanTitle, ignoreCase = true)) {
            parts.add(cleanCategory)
        }
        if (!date.isNullOrBlank()) {
            parts.add(date.trim())
        }
        parts.joinToString(" • ")
    }

    Surface(
        shape = RoundedCornerShape(NexTheme.radius.lg),
        color = backgroundColor,
        border = BorderStroke(1.dp, statusInfo?.color?.copy(alpha = 0.12f) ?: colors.borderSubtle),
        modifier = modifier.fillMaxWidth(),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(horizontal = spacing.md, vertical = spacing.md)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(accentColor.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
            }

            statusInfo?.let { info ->
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = info.color.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = info.label,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = info.color
                    )
                }
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.textSecondary.copy(alpha = 0.5f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private data class StatusStyle(
    val color: Color,
    val label: String
)

@Preview(showBackground = true)
@Composable
private fun WorkItemPreview() {
    NexTrackTheme {
        Surface(color = NexTheme.colors.background) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
              ) {
                WorkItem(
                    title = "Modern House Design",
                    category = "Architecture",
                    status = "In Progress",
                    id = 101L,
                    location = "New York",
                    onClick = {}
                )
                WorkItem(
                    title = "Garden Landscape",
                    category = "Garden Landscape",
                    status = "Pending",
                    id = 102L,
                    location = "California",
                    onClick = {}
                )
                WorkItem(
                    title = "E-commerce Website",
                    category = "Development",
                    status = "In Progress",
                    progress = 100,
                    isFullyPaid = false,
                    id = 104L,
                    onClick = {}
                )
            }
        }
    }
}
