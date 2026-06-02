package com.nazrul.nextrack.features.backup

import androidx.compose.animation.*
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
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.domain.sync.SyncStatus
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.components.StaggeredEntrance
import com.nazrul.nextrack.core.ui.theme.*
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun BackupScreen(viewModel: BackupViewModel = hiltViewModel()) {
    val uiEvent by viewModel.uiEvent.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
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

    BackupScreenContent(
        syncStatus = syncStatus,
        onBackupClick = { viewModel.backupToCloud() },
        onRestoreClick = { viewModel.restoreFromCloud() },
        onExportClick = { viewModel.onExportClick(it) },
        onImportClick = { viewModel.importData(it) },
        snackbarHostState = snackbarHostState,
    )
}

@Composable
private fun BackupScreenContent(
    syncStatus: SyncStatus,
    onBackupClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onExportClick: ((String) -> Unit) -> Unit,
    onImportClick: (String) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    var jsonToImport by remember { mutableStateOf("") }
    var exportedJson by remember { mutableStateOf("") }
    var showImport by remember { mutableStateOf(false) }
    var showContent by remember { mutableStateOf(value = false) }
    if (LocalInspectionMode.current) showContent = true
    val isSyncing = syncStatus is SyncStatus.Uploading || syncStatus is SyncStatus.Downloading

    LaunchedEffect(Unit) { showContent = true }

    NexTrackScaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = NexTheme.spacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.xl)
        ) {
            Spacer(Modifier.height(spacing.md))

            // Header
            StaggeredEntrance(visible = showContent, index = 0) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    Text("Data & Backup", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    Text("Keep your data safe and synced across devices", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                }
            }

            // Sync status card
            StaggeredEntrance(visible = showContent, index = 1) {
                SyncStatusCard(syncStatus = syncStatus, isSyncing = isSyncing)
            }

            // Progress indicator
            AnimatedVisibility(visible = isSyncing) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    LinearProgressIndicator(
                        Modifier.fillMaxWidth().height(spacing.xs).clip(CircleShape),
                        color = colors.primary, trackColor = colors.border
                    )
                    Text("Syncing your data...", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                }
            }

            // Cloud section
            StaggeredEntrance(visible = showContent, index = 2) {
                SectionLabel("CLOUD SYNC")
            }

            StaggeredEntrance(visible = showContent, index = 3) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                    ActionCard(
                        icon = Icons.Default.CloudUpload,
                        title = "Backup",
                        subtitle = "Upload to cloud",
                        color = colors.primary,
                        enabled = !isSyncing,
                        onClick = onBackupClick,
                        modifier = Modifier.weight(1f)
                    )
                    ActionCard(
                        icon = Icons.Default.CloudDownload,
                        title = "Restore",
                        subtitle = "Download from cloud",
                        color = colors.warning,
                        enabled = !isSyncing,
                        onClick = onRestoreClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Local section
            StaggeredEntrance(visible = showContent, index = 4) {
                SectionLabel("LOCAL BACKUP")
            }

            StaggeredEntrance(visible = showContent, index = 5) {
                ActionCard(
                    icon = Icons.Default.FileDownload,
                    title = "Export JSON",
                    subtitle = "Generate a local backup file you can save",
                    color = colors.accent,
                    onClick = { onExportClick { exportedJson = it } },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            AnimatedVisibility(visible = exportedJson.isNotBlank(), enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Surface(
                    color = colors.surfaceVariant,
                    shape = RoundedCornerShape(radius.md),
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.15f))
                ) {
                    Column(Modifier.padding(spacing.lg), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Backup Data", style = MaterialTheme.typography.labelMedium, color = colors.accent, fontWeight = FontWeight.SemiBold)
                            Text("${exportedJson.length} chars", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        }
                        AppTextField(
                            value = exportedJson, onValueChange = {},
                            label = "Copy this JSON",
                            modifier = Modifier.fillMaxWidth().heightIn(max = 120.dp),
                            singleLine = false
                        )
                    }
                }
            }

            StaggeredEntrance(visible = showContent, index = 6) {
                ActionCard(
                    icon = Icons.Default.FileUpload,
                    title = "Import JSON",
                    subtitle = "Restore from a previously exported backup",
                    color = colors.error,
                    onClick = { showImport = !showImport },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            AnimatedVisibility(visible = showImport, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Surface(
                    color = colors.surfaceVariant,
                    shape = RoundedCornerShape(radius.md),
                    border = BorderStroke(1.dp, colors.error.copy(alpha = 0.12f))
                ) {
                    Column(Modifier.padding(spacing.lg), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            Icon(Icons.Default.Warning, null, tint = colors.warning, modifier = Modifier.size(spacing.lg))
                            Text("This will replace all existing data", style = MaterialTheme.typography.labelSmall, color = colors.warning)
                        }
                        AppTextField(
                            value = jsonToImport, onValueChange = { jsonToImport = it },
                            label = "Paste JSON backup",
                            modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp),
                            singleLine = false
                        )
                        AppButton(
                            text = "Restore Data",
                            onClick = { onImportClick(jsonToImport) },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = jsonToImport.isNotBlank(),
                            containerColor = colors.error, contentColor = Color.White
                        )
                    }
                }
            }

            Spacer(Modifier.height(100.dp))
        }
    }
}

@Composable
private fun SyncStatusCard(syncStatus: SyncStatus, isSyncing: Boolean) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val (icon, label, color) = when (syncStatus) {
        is SyncStatus.Success -> Triple(Icons.Default.CloudDone, "Last synced: ${formatTimestamp(syncStatus.timestamp)}", colors.success)
        is SyncStatus.Uploading -> Triple(Icons.Default.Sync, "Uploading...", colors.primary)
        is SyncStatus.Downloading -> Triple(Icons.Default.Sync, "Downloading...", colors.primary)
        is SyncStatus.Retrying -> Triple(Icons.Default.Sync, "Retrying...", colors.primary)
        is SyncStatus.Error -> Triple(Icons.Default.CloudOff, "Sync failed", colors.error)
        is SyncStatus.Conflict -> Triple(Icons.Default.CloudOff, "Conflict detected", colors.error)
        else -> Triple(Icons.Default.CloudQueue, "Not synced yet", colors.textMuted)
    }

    Surface(
        color = color.copy(alpha = 0.06f),
        shape = RoundedCornerShape(radius.md),
        border = BorderStroke(1.dp, color.copy(alpha = 0.12f))
    ) {
        Row(
            Modifier.fillMaxWidth().padding(spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(color.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
            }
            Column(Modifier.weight(1f)) {
                Text("Cloud Status", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                Text(label, style = MaterialTheme.typography.labelSmall, color = color)
            }
            if (!isSyncing && (syncStatus is SyncStatus.Success)) {
                Icon(Icons.Default.CheckCircle, null, tint = colors.success, modifier = Modifier.size(spacing.xl))
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val colors = NexTheme.colors
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = colors.textMuted,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.2.sp
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActionCard(
    icon: ImageVector, title: String, subtitle: String, color: Color,
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    Surface(
        onClick = onClick, enabled = enabled, modifier = modifier,
        shape = RoundedCornerShape(radius.lg),
        color = colors.surface,
    ) {
        Row(Modifier.padding(spacing.lg), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(color.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = color, modifier = Modifier.size(spacing.xl))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = if (enabled) colors.textPrimary else colors.textMuted)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = if (enabled) colors.textMuted else colors.textMuted)
            }
        }
    }
}

private fun formatTimestamp(timestamp: Long): String {
    return java.text.SimpleDateFormat("MMM dd, hh:mm a", java.util.Locale.getDefault()).format(java.util.Date(timestamp))
}

@Preview(showBackground = true)
@Composable
fun BackupScreenPreview() {
    NexTrackTheme {
        BackupScreenContent(
            syncStatus = SyncStatus.Success(System.currentTimeMillis()),
            onBackupClick = {},
            onRestoreClick = {},
            onExportClick = { it("{ \"data\": \"sample\" }") },
            onImportClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun BackupScreenSyncingPreview() {
    NexTrackTheme {
        BackupScreenContent(
            syncStatus = SyncStatus.Uploading("transactions", 0.5f),
            onBackupClick = {},
            onRestoreClick = {},
            onExportClick = {},
            onImportClick = {}
        )
    }
}
