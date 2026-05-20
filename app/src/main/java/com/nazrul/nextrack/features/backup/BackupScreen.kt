package com.nazrul.nextrack.features.backup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.repository.SyncStatus
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppTextField
import com.nazrul.nextrack.core.ui.components.StaggeredEntrance
import com.nazrul.nextrack.core.ui.theme.*

@Composable
fun BackupScreen(viewModel: BackupViewModel = hiltViewModel(), onNavigateToSmsDebug: () -> Unit = {}) {
    val uiEvent by viewModel.uiEvent.collectAsState()
    val syncStatus by viewModel.syncStatus.collectAsState()
    var jsonToImport by remember { mutableStateOf("") }
    var exportedJson by remember { mutableStateOf("") }
    var showImport by remember { mutableStateOf(false) }
    var showContent by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { showContent = true }
    LaunchedEffect(uiEvent) {
        when (uiEvent) {
            is BackupUiEvent.Success -> { snackbarHostState.showSnackbar((uiEvent as BackupUiEvent.Success).message); viewModel.resetEvent() }
            is BackupUiEvent.Error -> { snackbarHostState.showSnackbar((uiEvent as BackupUiEvent.Error).message); viewModel.resetEvent() }
            else -> {}
        }
    }

    Scaffold(containerColor = NexTheme.colors.background, snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = NexTheme.spacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(NexTheme.spacing.lg)
        ) {
            Spacer(Modifier.height(NexTheme.spacing.md))

            // Header
            StaggeredEntrance(visible = showContent, index = 0) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Data & Backup", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = NexTheme.colors.textPrimary)
                    Text("Keep your data safe and synced", style = MaterialTheme.typography.bodyMedium, color = NexTheme.colors.textMuted)
                }
            }

            // Sync status indicator
            if (syncStatus is SyncStatus.Success) {
                StaggeredEntrance(visible = showContent, index = 1) {
                    Surface(
                        color = Success400.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Success400.copy(alpha = 0.15f))
                    ) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.CloudDone, null, tint = Success400, modifier = Modifier.size(18.dp))
                            Text(
                                "Last synced: ${java.text.SimpleDateFormat("MMM dd, hh:mm a", java.util.Locale.getDefault()).format(java.util.Date((syncStatus as SyncStatus.Success).timestamp))}",
                                style = MaterialTheme.typography.labelMedium, color = Success400
                            )
                        }
                    }
                }
            }

            // Cloud actions
            StaggeredEntrance(visible = showContent, index = 2) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ActionCard(
                        icon = Icons.Default.CloudUpload,
                        title = "Backup",
                        subtitle = "Save to cloud",
                        color = Primary400,
                        enabled = syncStatus !is SyncStatus.Syncing,
                        onClick = { viewModel.backupToCloud() },
                        modifier = Modifier.weight(1f)
                    )
                    ActionCard(
                        icon = Icons.Default.CloudDownload,
                        title = "Restore",
                        subtitle = "From cloud",
                        color = Warning400,
                        enabled = syncStatus !is SyncStatus.Syncing,
                        onClick = { viewModel.restoreFromCloud() },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (syncStatus is SyncStatus.Syncing) {
                LinearProgressIndicator(Modifier.fillMaxWidth().clip(CircleShape), color = Primary400, trackColor = Neutral750)
            }

            // Export
            StaggeredEntrance(visible = showContent, index = 3) {
                ActionCard(
                    icon = Icons.Default.FileDownload,
                    title = "Export JSON",
                    subtitle = "Generate a local backup file",
                    color = Accent400,
                    onClick = { viewModel.onExportClick { exportedJson = it } },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (exportedJson.isNotBlank()) {
                Surface(color = Neutral850, shape = RoundedCornerShape(12.dp)) {
                    AppTextField(
                        value = exportedJson, onValueChange = {},
                        label = "Backup JSON (Copy this)",
                        modifier = Modifier.fillMaxWidth().heightIn(max = 150.dp),
                        singleLine = false
                    )
                }
            }

            // Import
            StaggeredEntrance(visible = showContent, index = 4) {
                ActionCard(
                    icon = Icons.Default.FileUpload,
                    title = "Import JSON",
                    subtitle = "Restore from a local backup",
                    color = Error400,
                    onClick = { showImport = !showImport },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (showImport) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppTextField(
                        value = jsonToImport, onValueChange = { jsonToImport = it },
                        label = "Paste JSON backup here",
                        modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp),
                        singleLine = false
                    )
                    AppButton(
                        text = "Restore Data",
                        onClick = { viewModel.importData(jsonToImport) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = jsonToImport.isNotBlank(),
                        containerColor = Error500, contentColor = Color.White
                    )
                }
            }

            // Developer tools
            StaggeredEntrance(visible = showContent, index = 5) {
                ActionCard(
                    icon = Icons.Default.BugReport,
                    title = "SMS Debug",
                    subtitle = "Test DBBL message detection",
                    color = Primary400,
                    onClick = onNavigateToSmsDebug,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(100.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActionCard(
    icon: ImageVector, title: String, subtitle: String, color: Color,
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true
) {
    Surface(
        onClick = onClick, enabled = enabled, modifier = modifier,
        shape = RoundedCornerShape(NexTheme.radius.lg),
        color = NexTheme.colors.surface,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(color.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = NexTheme.colors.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = NexTheme.colors.textMuted)
            }
        }
    }
}
