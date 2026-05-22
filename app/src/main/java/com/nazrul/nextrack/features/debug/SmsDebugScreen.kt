package com.nazrul.nextrack.features.debug

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.theme.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmsDebugScreen(
    onBack: () -> Unit,
    viewModel: SmsDebugViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val results by viewModel.results.collectAsStateWithLifecycle()
    val isRunning by viewModel.isRunning.collectAsStateWithLifecycle()

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "SMS Debug",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item {
                AppButton(
                    onClick = { viewModel.runDbblTest() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isRunning,
                    containerColor = colors.primary
                ) {
                    if (isRunning) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    else { Icon(Icons.Default.BugReport, null); Spacer(Modifier.width(spacing.sm)); Text("Run DBBL SMS Test") }
                }
            }

            item {
                AppButton(
                    onClick = { viewModel.runInboxScan() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isRunning,
                    containerColor = colors.accent
                ) {
                    Icon(Icons.Default.Inbox, null); Spacer(Modifier.width(spacing.sm)); Text("Scan Real Inbox (16216)")
                }
            }

            if (results.isNotEmpty()) {
                item {
                    Text("Results (${results.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                }
            }

            items(results) { result ->
                Surface(
                    shape = RoundedCornerShape(radius.md),
                    color = if (result.success) colors.success.copy(alpha = 0.08f) else colors.error.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, if (result.success) colors.success.copy(alpha = 0.2f) else colors.error.copy(alpha = 0.2f))
                ) {
                    Column(Modifier.padding(spacing.md), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            Icon(
                                if (result.success) Icons.Default.CheckCircle else Icons.Default.Error,
                                null, tint = if (result.success) colors.success else colors.error, modifier = Modifier.size(16.dp)
                            )
                            Text(result.label, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                        }
                        Text(result.smsPreview, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 2)
                        if (result.details.isNotBlank()) {
                            Text(result.details, style = MaterialTheme.typography.labelSmall, color = if (result.success) colors.success else colors.error)
                        }
                    }
                }
            }
        }
    }
}
