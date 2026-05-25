package com.nazrul.nextrack.features.work.details

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nazrul.nextrack.core.domain.model.Wallet
import com.nazrul.nextrack.core.domain.model.WorkLog
import com.nazrul.nextrack.core.domain.model.WorkLogStep
import com.nazrul.nextrack.core.ui.components.AppBottomSheet
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.theme.NexTheme
import com.nazrul.nextrack.features.common.WalletSmallCard
import com.nazrul.nextrack.features.dashboard.formatToBDT
import androidx.compose.ui.tooling.preview.Preview
import com.nazrul.nextrack.core.ui.theme.NexTrackTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ── Step Row ─────────────────────────────────────────────────────────────────

private val STEP_DATE_FORMATTER = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StepRow(
    step: WorkLogStep, isFirst: Boolean, isLast: Boolean, isClickable: Boolean, onToggle: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(NexTheme.radius.md))
            .clickable(enabled = isClickable) { onToggle() },
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(24.dp)
                .fillMaxHeight()
        ) {
            // Top part of the line (connecting from previous)
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(spacing.md)
                    .background(
                        if (isFirst) Color.Transparent
                        else if (step.isCompleted) colors.success.copy(alpha = 0.3f)
                        else colors.divider.copy(alpha = 0.5f)
                    )
            )

            // Icon
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        if (step.isCompleted) colors.success.copy(alpha = 0.12f)
                        else if (isClickable) colors.primary.copy(alpha = 0.12f)
                        else colors.textMuted.copy(alpha = 0.05f)
                    ), contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (step.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (step.isCompleted) colors.success
                    else if (isClickable) colors.primary
                    else colors.textMuted,
                    modifier = Modifier.size(if (step.isCompleted) 18.dp else 16.dp)
                )
            }

            // Bottom part of the line (connecting to next)
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(
                        if (isLast) Color.Transparent
                        else if (step.isCompleted) colors.success.copy(alpha = 0.3f)
                        else colors.divider.copy(alpha = 0.5f)
                    )
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = spacing.md, bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = step.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (step.isCompleted) FontWeight.SemiBold else FontWeight.Bold,
                    color = if (step.isCompleted) colors.textMuted else colors.textPrimary
                )

                if (step.isCompleted && step.completedAt != null) {
                    Text(
                        text = STEP_DATE_FORMATTER.format(Date(step.completedAt!!)),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }
            }

            if (step.description.isNotBlank()) {
                Text(
                    text = step.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}


// ── Record Payment Modal ──────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordPaymentModal(
    wallets: List<Wallet>,
    remaining: Double,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, walletId: Long, note: String) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var selectedWallet by remember { mutableStateOf(wallets.firstOrNull()) }
    var note by remember { mutableStateOf("") }
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardPaddingLarge)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(spacing.xl)
        ) {
            Text(
                "Record Payment",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )

            if (remaining > 0) {
                Surface(
                    shape = RoundedCornerShape(NexTheme.radius.md),
                    color = colors.warning.copy(alpha = 0.1f)
                ) {
                    Text(
                        text = "Remaining: ${remaining.formatToBDT()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.warning,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.sm)
                    )
                }
            }

            AppTextField(
                value = amount,
                onValueChange = { if (it.all { ch -> ch.isDigit() || ch == '.' }) amount = it },
                label = "Amount (৳)",
                placeholder = "0.00",
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            if (wallets.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Text(
                        "Received In",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(spacing.md)
                    ) {
                        wallets.forEach { wallet ->
                            WalletSmallCard(
                                wallet = wallet,
                                isSelected = selectedWallet?.id == wallet.id,
                                onClick = { selectedWallet = wallet })
                        }
                    }
                }
            }

            AppTextField(
                value = note,
                onValueChange = { note = it },
                label = "Note (Optional)",
                placeholder = "Add details...",
                modifier = Modifier.fillMaxWidth()
            )

            AppButton(
                text = "Record Payment",
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    selectedWallet?.let { onConfirm(amt, it.id, note) }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = (amount.toDoubleOrNull() ?: 0.0) > 0 && selectedWallet != null
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ── Edit Project Sheet ────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProjectSheet(
    project: WorkLog, onDismiss: () -> Unit, onStatusChange: (String) -> Unit, onDelete: () -> Unit
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val statuses = listOf("Pending", "Confirmed", "In Progress", "Completed", "Cancelled")

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardPaddingLarge)
                .navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {
            Text(
                "Project Actions",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )

            Text(
                "Change Status",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary
            )

            statuses.filter { it != project.status }.forEach { status ->
                OutlinedButton(
                    onClick = { onStatusChange(status) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(NexTheme.radius.md)
                ) {
                    Text(status)
                }
            }

            HorizontalDivider(color = colors.divider)

            OutlinedButton(
                onClick = { showDeleteConfirm = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(NexTheme.radius.md),
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.error),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error)
            ) {
                Text("Delete Project")
            }

            Spacer(modifier = Modifier.height(spacing.sm))
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Project?") },
            text = { Text("This will permanently delete \"${project.title}\" and all its data.") },
            confirmButton = {
                TextButton(onClick = { showDeleteConfirm = false; onDelete() }) {
                    Text("Delete", color = colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            })
    }
}

// ── Previews ─────────────────────────────────────────────────────────────────

@Preview(showBackground = true)
@Composable
fun RecordPaymentModalPreview() {
    val wallets = remember {
        listOf(
            Wallet(id = 1, name = "Cash", type = "Wallet", balance = 5000.0),
            Wallet(id = 2, name = "bKash", type = "Mobile Banking", balance = 12000.0),
            Wallet(id = 3, name = "Bank", type = "Savings", balance = 45000.0)
        )
    }
    NexTrackTheme {
        RecordPaymentModal(
            wallets = wallets,
            remaining = 2500.0,
            onDismiss = {},
            onConfirm = { _, _, _ -> }
        )
    }
}
