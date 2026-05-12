package com.nazrul.nextrack.features.backup

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.repository.SyncStatus
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppCard
import com.nazrul.nextrack.core.ui.components.AppTextField
import com.nazrul.nextrack.core.ui.theme.*

@Composable
fun BackupScreen(
    viewModel: BackupViewModel = hiltViewModel()
) {
    val uiEvent by viewModel.uiEvent.collectAsState()
    val syncStatus by viewModel.syncStatus.collectAsState()
    var jsonToImport by remember { mutableStateOf("") }
    var exportedJson by remember { mutableStateOf("") }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiEvent) {
        when (uiEvent) {
            is BackupUiEvent.Success -> {
                snackbarHostState.showSnackbar((uiEvent as BackupUiEvent.Success).message)
                viewModel.resetEvent()
            }
            is BackupUiEvent.Error -> {
                snackbarHostState.showSnackbar((uiEvent as BackupUiEvent.Error).message)
                viewModel.resetEvent()
            }
            else -> {}
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.xxl)
        ) {
            Spacer(Modifier.height(8.dp))

            // Cloud Backup/Restore
            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.sm)) {
                    Text("Cloud Sync", style = MaterialTheme.typography.titleMedium, color = Neutral100)
                    Text(
                        "Backup or restore your data to/from Firebase cloud. Requires sign-in.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Neutral400
                    )
                    when (syncStatus) {
                        is SyncStatus.Syncing -> {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        is SyncStatus.Success -> {
                            Text(
                                "Last synced: ${java.text.SimpleDateFormat("MMM dd, hh:mm a", java.util.Locale.getDefault()).format(java.util.Date((syncStatus as SyncStatus.Success).timestamp))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Success400
                            )
                        }
                        is SyncStatus.Error -> {
                            Text(
                                (syncStatus as SyncStatus.Error).message,
                                style = MaterialTheme.typography.bodySmall,
                                color = Error500
                            )
                        }
                        else -> {}
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AppButton(
                            text = "Backup to Cloud",
                            onClick = { viewModel.backupToCloud() },
                            modifier = Modifier.weight(1f),
                            enabled = syncStatus !is SyncStatus.Syncing
                        )
                        AppButton(
                            text = "Restore from Cloud",
                            onClick = { viewModel.restoreFromCloud() },
                            modifier = Modifier.weight(1f),
                            enabled = syncStatus !is SyncStatus.Syncing,
                            containerColor = Warning400,
                            contentColor = Neutral900
                        )
                    }
                }
            }

            // Local JSON Export
            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.sm)) {
                    Text("Export Data", style = MaterialTheme.typography.titleMedium, color = Neutral100)
                    Text(
                        "Export your entire app data to a JSON format. You can copy this and save it safely.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Neutral400
                    )
                    AppButton(
                        text = "Generate Backup JSON",
                        onClick = {
                            viewModel.onExportClick { exportedJson = it }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (exportedJson.isNotBlank()) {
                        AppTextField(
                            value = exportedJson,
                            onValueChange = {},
                            label = "Backup JSON (Copy this)",
                            modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp),
                            singleLine = false
                        )
                    }
                }
            }

            // Local JSON Restore
            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.sm)) {
                    Text("Restore Data", style = MaterialTheme.typography.titleMedium, color = Neutral100)
                    Text(
                        "Paste a previously exported JSON backup here to restore your data. This will overwrite current data!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Warning400
                    )
                    AppTextField(
                        value = jsonToImport,
                        onValueChange = { jsonToImport = it },
                        label = "Paste JSON here",
                        modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp),
                        singleLine = false
                    )
                    AppButton(
                        text = "Restore from JSON",
                        onClick = {
                            viewModel.importData(jsonToImport)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = jsonToImport.isNotBlank(),
                        containerColor = Error500,
                        contentColor = Neutral100
                    )
                }
            }
        }
    }
}
