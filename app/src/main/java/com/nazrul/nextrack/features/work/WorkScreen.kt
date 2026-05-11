package com.nazrul.nextrack.features.work

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.ui.components.AppTimelineItem
import com.nazrul.nextrack.core.ui.components.SkeletonLoader
import com.nazrul.nextrack.core.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkScreen(
    onNavigateToAddWork: (Long) -> Unit = {},
    viewModel: WorkViewModel = hiltViewModel()
) {
    val workLogs by viewModel.workLogs.collectAsState()
    val clients by viewModel.clients.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }

    Scaffold(
        containerColor = Neutral900,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onNavigateToAddWork(System.currentTimeMillis()) },
                containerColor = Primary500,
                contentColor = Color.Black,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 80.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Work")
            }
        }
    ) { padding ->
        if (isLoading) {
            Column(modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()).padding(NexTheme.spacing.lg)) {
                repeat(5) {
                    SkeletonLoader(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .padding(vertical = NexTheme.spacing.sm)
                    )
                }
            }
        } else {
            if (workLogs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()), contentAlignment = Alignment.Center) {
                    Text("No work logs found. Add one to get started!", style = MaterialTheme.typography.bodyLarge, color = Neutral500)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = padding.calculateTopPadding() + NexTheme.spacing.lg,
                        bottom = 140.dp
                    )
                ) {
                    itemsIndexed(
                        items = workLogs,
                        key = { _, log -> log.id }
                    ) { index, log ->
                        val client = clients.find { it.id == log.networkEntityId }
                        
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = {
                                if (it == SwipeToDismissBoxValue.EndToStart && log.status != "Completed") {
                                    viewModel.updateStatus(log, "Completed")
                                    true
                                } else false
                            }
                        )

                        SwipeToDismissBox(
                            state = dismissState,
                            enableDismissFromStartToEnd = false,
                            backgroundContent = {
                                val color = if (dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart) {
                                    Success400.copy(alpha = 0.8f)
                                } else Color.Transparent
                                
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(color)
                                        .padding(horizontal = NexTheme.spacing.xl),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = "Complete",
                                        tint = Color.White
                                    )
                                }
                            }
                        ) {
                            AppTimelineItem(
                                title = "${log.title} (${client?.name ?: "Unknown"})",
                                time = dateFormat.format(Date(log.date)),
                                description = "${log.status} • ${log.category}\n${log.description}",
                                isLast = index == workLogs.size - 1
                            )
                        }
                    }
                }
            }
        }
    }
}
