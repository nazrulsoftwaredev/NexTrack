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
import com.nazrul.nextrack.core.ui.theme.*
import com.nazrul.nextrack.features.dashboard.formatToBDT

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonDuesScreen(
    onBack: () -> Unit,
    onNavigateToDueDetails: (Long) -> Unit,
    viewModel: PersonDuesViewModel = hiltViewModel()
) {
    val dues by viewModel.dues.collectAsState()
    val person by viewModel.person.collectAsState()
    val dueType by viewModel.dueType.collectAsState()

    val accentColor = if (dueType == "Receivable") Success400 else Warning400
    val totalRemaining = remember(dues) { dues.sumOf { it.remainingAmount } }
    val totalAmount = remember(dues) { dues.sumOf { it.totalAmount } }

    Scaffold(
        containerColor = Neutral900,
        topBar = {
            AppTopBar(
                title = person?.name ?: "Dues",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Neutral200)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Summary header
            item {
                Surface(color = Neutral850, shape = RoundedCornerShape(20.dp)) {
                    Column(
                        Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            color = Neutral500
                        )
                        if (totalAmount > 0) {
                            val progress = ((totalAmount - totalRemaining) / totalAmount).toFloat()
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                color = accentColor,
                                trackColor = Neutral750
                            )
                            Text(
                                text = "Paid: ${(totalAmount - totalRemaining).formatToBDT()} of ${totalAmount.formatToBDT()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Neutral500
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
                    color = Neutral100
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
