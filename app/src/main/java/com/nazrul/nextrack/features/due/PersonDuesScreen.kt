package com.nazrul.nextrack.features.due

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.model.*
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonDuesScreen(
    onBack: () -> Unit,
    onNavigateToDueDetails: (Long) -> Unit,
    viewModel: PersonDuesViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val dues by viewModel.dues.collectAsStateWithLifecycle()
    val person by viewModel.person.collectAsStateWithLifecycle()
    val dueType by viewModel.dueType.collectAsStateWithLifecycle()

    val accentColor = if (dueType == "Receivable") colors.success else colors.warning
    val totalRemaining = remember(dues) { dues.sumOf { it.remainingAmount } }
    val totalAmount = remember(dues) { dues.sumOf { it.totalAmount } }

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = person?.name ?: "Dues",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {
            // Summary header
            item {
                Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(radius.xl)) {
                    Column(
                        Modifier.fillMaxWidth().padding(spacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        Text(
                            text = totalRemaining.formatToBDT(),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                        Text(
                            text = "Total Remaining from ${dues.size} dues",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textMuted
                        )
                        if (totalAmount > 0) {
                            val progress = ((totalAmount - totalRemaining) / totalAmount).toFloat()
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().height(spacing.sm).clip(CircleShape),
                                color = accentColor,
                                trackColor = colors.border
                            )
                            Text(
                                text = "Paid: ${(totalAmount - totalRemaining).formatToBDT()} of ${totalAmount.formatToBDT()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textMuted
                            )
                        }
                    }
                }
            }

            // Individual dues list
            item {
                Text(
                    "All Dues",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            }

            items(dues.sortedByDescending { it.dueDate }, key = { it.id }) { due ->
                DueCard(
                    due = due,
                    person = person,
                    onClick = { onNavigateToDueDetails(due.id) },
                    onLongClick = {}
                )
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}
