package com.nazrul.nextrack.features.due

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.tooling.preview.Preview
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.domain.model.*
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.SkeletonLoader
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.dashboard.formatToBDT
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType

// ─── Loading State ────────────────────────────────────────────────────────────

@Composable
fun LoadingState() {
    val spacing = NexTheme.spacing
    Column(
        Modifier
            .fillMaxSize()
            .padding(spacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        repeat(5) {
            SkeletonLoader(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .clip(RoundedCornerShape(NexTheme.radius.lg))
            )
        }
    }
}

// ─── Empty State ──────────────────────────────────────────────────────────────

@Composable
fun DueEmptyState(tab: Int, onAddClick: () -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val isReceivable = tab == 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(spacing.screenPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (isReceivable) Icons.Default.AccountBalanceWallet else Icons.Default.Payments,
                contentDescription = null,
                tint = colors.primary.copy(alpha = 0.5f),
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(Modifier.height(spacing.lg))
        Text(
            text = if (isReceivable) "No receivables yet" else "No payables yet",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary
        )
        Spacer(Modifier.height(spacing.sm))
        Text(
            text = if (isReceivable) "Track money others owe you" else "Track money you owe others",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted
        )
        Spacer(Modifier.height(spacing.xl))
        AppButton(onClick = onAddClick, containerColor = colors.primary) {
            Icon(Icons.Default.Add, null)
            Spacer(Modifier.width(spacing.sm))
            Text("Add Due", fontWeight = FontWeight.Bold)
        }
    }
}

// ─── DueCard (single due, used in PersonDuesScreen) ──────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DueCard(
    due: Due,
    person: NetworkEntity?,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val accentColor = when (due.statusType) {
        DueStatus.Overdue -> colors.error
        DueStatus.Completed -> colors.success
        DueStatus.Partial -> colors.warning
        else -> colors.primary
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(radius.lg),
        color = colors.card,
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = person?.name?.take(1)?.uppercase() ?: "?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            }
            Spacer(Modifier.width(spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = person?.name ?: "Unknown",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (due.subType == PayableSubType.Store) "Store Due" else due.dueDate.getRelativeDate(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = due.remainingAmount.formatToBDT(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                DueStatusChip(due.statusType)
            }
        }
    }
}

// ─── ProfessionalDueCard (single due in main DueScreen) ──────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProfessionalDueCard(
    due: Due,
    person: NetworkEntity?,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val accentColor = when (due.statusType) {
        DueStatus.Overdue -> colors.error
        DueStatus.Completed -> colors.success
        DueStatus.Partial -> colors.warning
        DueStatus.DueToday -> colors.warning
        else -> if (due.type == DueType.Receivable) colors.success else colors.primary
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(radius.xl),
        color = colors.card,
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Column(modifier = Modifier.padding(spacing.lg)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = person?.name?.take(1)?.uppercase() ?: "?",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                }
                Spacer(Modifier.width(spacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = person?.name ?: "Unknown",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (due.subType == PayableSubType.Store) "Store Due" else due.dueDate.getRelativeDate(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (due.statusType == DueStatus.Overdue && due.subType != PayableSubType.Store) colors.error else colors.textMuted
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = due.remainingAmount.formatToBDT(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor
                    )
                    DueStatusChip(due.statusType)
                }
            }

            if (due.totalAmount > 0 && due.paidAmount > 0) {
                Spacer(Modifier.height(spacing.sm))
                LinearProgressIndicator(
                    progress = { due.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape),
                    color = accentColor,
                    trackColor = colors.surfaceVariant
                )
            }
        }
    }
}

// ─── ProfessionalGroupedDueCard (multiple dues per person) ───────────────────

@Composable
fun ProfessionalGroupedDueCard(
    group: PersonDueGroup,
    person: NetworkEntity?,
    dueType: DueType,
    onClick: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val accentColor = if (group.hasOverdue) colors.error
    else if (dueType == DueType.Receivable) colors.success
    else colors.warning

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(radius.xl),
        color = colors.card,
        border = BorderStroke(1.dp, colors.borderSubtle),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(spacing.lg)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = person?.name?.take(1)?.uppercase() ?: "?",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                }
                Spacer(Modifier.width(spacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = person?.name ?: "Unknown",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${group.dueCount} dues",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                        if (group.hasOverdue) {
                            Surface(
                                shape = CircleShape,
                                color = colors.error.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = "Overdue",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.error,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = group.totalRemaining.formatToBDT(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor
                    )
                    Text(
                        text = "total",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }
            }

            val progress = if (group.totalAmount > 0)
                ((group.totalAmount - group.totalRemaining) / group.totalAmount).toFloat().coerceIn(0f, 1f)
            else 0f

            if (progress > 0f) {
                Spacer(Modifier.height(spacing.sm))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape),
                    color = accentColor,
                    trackColor = colors.surfaceVariant
                )
            }
        }
    }
}

// ─── QuickDueActions ─────────────────────────────────────────────────────────

@Composable
fun QuickDueActions(
    due: Due,
    person: NetworkEntity?,
    onAction: (String) -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(spacing.lg)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        Text(
            text = person?.name ?: "Due",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )
        Text(
            text = due.remainingAmount.formatToBDT(),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )
        Spacer(Modifier.height(spacing.sm))

        if (!due.isCompleted) {
            QuickActionRow(
                icon = Icons.Default.Payments,
                label = "Record Payment",
                tint = colors.success,
                onClick = { onAction("pay") }
            )
        }
        QuickActionRow(
            icon = Icons.Default.Info,
            label = "View Details",
            tint = colors.primary,
            onClick = { onAction("view") }
        )
        QuickActionRow(
            icon = Icons.Default.Edit,
            label = "Edit Due",
            tint = colors.textSecondary,
            onClick = { onAction("edit") }
        )
        QuickActionRow(
            icon = Icons.Default.Delete,
            label = "Delete Due",
            tint = colors.error,
            onClick = { onAction("delete") }
        )
    }
}

@Composable
private fun QuickActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(radius.md),
        color = colors.surfaceVariant.copy(alpha = 0.4f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
        }
    }
}

// ─── EditDueModal ─────────────────────────────────────────────────────────────

@Composable
fun EditDueModal(
    due: Due,
    onDismiss: () -> Unit,
    onConfirm: (Due) -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    var amount by remember { mutableStateOf(due.totalAmount.toString()) }
    var notes by remember { mutableStateOf(due.notes) }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(radius.xl),
            color = colors.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(spacing.xl),
                verticalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                Text(
                    "Edit Due",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )

                AppTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = "Amount",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )

                AppTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Notes"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.md)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(radius.lg)
                    ) {
                        Text("Cancel", color = colors.textSecondary)
                    }
                    AppButton(
                        onClick = {
                            val parsed = amount.toDoubleOrNull() ?: return@AppButton
                            onConfirm(due.copy(totalAmount = parsed, notes = notes))
                        },
                        modifier = Modifier.weight(1f),
                        containerColor = colors.primary
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ─── DueStatusChip ────────────────────────────────────────────────────────────

@Composable
fun DueStatusChip(status: DueStatus) {
    val colors = NexTheme.colors
    val (bg, fg, label) = when (status) {
        DueStatus.Overdue -> Triple(colors.error.copy(alpha = 0.12f), colors.error, "Overdue")
        DueStatus.Completed -> Triple(colors.success.copy(alpha = 0.12f), colors.success, "Paid")
        DueStatus.Partial -> Triple(colors.warning.copy(alpha = 0.12f), colors.warning, "Partial")
        DueStatus.DueToday -> Triple(colors.warning.copy(alpha = 0.12f), colors.warning, "Today")
        DueStatus.Upcoming -> Triple(colors.primary.copy(alpha = 0.10f), colors.primary, "Upcoming")
    }
    Surface(shape = CircleShape, color = bg) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg
        )
    }
}

// ─── Previews ─────────────────────────────────────────────────────────────────

private val _previewPerson = NetworkEntity(
    id = 1L, name = "Rahim Uddin", phone = "01700000000", relationshipType = "Client"
)

private val _previewDue = Due(
    id = 1L, networkEntityId = 1L, type = DueType.Receivable,
    totalAmount = 15000.0, dueDate = System.currentTimeMillis() + 86400000L * 3,
    status = "Pending", notes = "Project payment"
)

private val _previewOverdueDue = Due(
    id = 2L, networkEntityId = 1L, type = DueType.Payable,
    totalAmount = 8000.0, dueDate = System.currentTimeMillis() - 86400000L * 2,
    status = "Partial",
    paymentHistory = listOf(DuePayment(id = 1L, dueId = 2L, walletId = 1L, amount = 3000.0, paidAt = System.currentTimeMillis()))
)

private val _previewGroup = PersonDueGroup(
    personId = 1L,
    dues = listOf(_previewDue, _previewOverdueDue),
    totalRemaining = 20000.0,
    totalAmount = 23000.0,
    dueCount = 2,
    hasOverdue = true,
    latestDueDate = _previewDue.dueDate
)

@Preview(showBackground = true)
@Composable
private fun ProfessionalDueCardPreview() {
    NexTrackTheme {
        ProfessionalDueCard(due = _previewDue, person = _previewPerson, onClick = {}, onLongClick = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfessionalDueCardOverduePreview() {
    NexTrackTheme {
        ProfessionalDueCard(due = _previewOverdueDue, person = _previewPerson, onClick = {}, onLongClick = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfessionalGroupedDueCardPreview() {
    NexTrackTheme {
        ProfessionalGroupedDueCard(group = _previewGroup, person = _previewPerson, dueType = DueType.Receivable, onClick = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun DueEmptyStateReceivablePreview() {
    NexTrackTheme { DueEmptyState(tab = 0, onAddClick = {}) }
}

@Preview(showBackground = true)
@Composable
private fun DueEmptyStatePayablePreview() {
    NexTrackTheme { DueEmptyState(tab = 1, onAddClick = {}) }
}

@Preview(showBackground = true)
@Composable
private fun QuickDueActionsPreview() {
    NexTrackTheme {
        QuickDueActions(due = _previewDue, person = _previewPerson, onAction = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun DueCardPreview() {
    NexTrackTheme {
        DueCard(due = _previewOverdueDue, person = _previewPerson, onClick = {}, onLongClick = {})
    }
}
