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
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmsDebugScreen(
    onBack: () -> Unit,
    viewModel: SmsDebugViewModel = hiltViewModel()
) {
    val results by viewModel.results.collectAsState()
    val isRunning by viewModel.isRunning.collectAsState()

    Scaffold(
        containerColor = NexTheme.colors.background,
        topBar = {
            AppTopBar(
                title = "SMS Debug",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Neutral200)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Button(
                    onClick = { viewModel.runDbblTest() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isRunning,
                    colors = ButtonDefaults.buttonColors(containerColor = Primary500)
                ) {
                    if (isRunning) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    else { Icon(Icons.Default.BugReport, null); Spacer(Modifier.width(8.dp)); Text("Run DBBL SMS Test") }
                }
            }

            item {
                Button(
                    onClick = { viewModel.runInboxScan() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isRunning,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent500)
                ) {
                    Icon(Icons.Default.Inbox, null); Spacer(Modifier.width(8.dp)); Text("Scan Real Inbox (16216)")
                }
            }

            if (results.isNotEmpty()) {
                item {
                    Text("Results (${results.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Neutral100)
                }
            }

            items(results) { result ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (result.success) Success400.copy(alpha = 0.08f) else Error400.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, if (result.success) Success400.copy(alpha = 0.2f) else Error400.copy(alpha = 0.2f))
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                if (result.success) Icons.Default.CheckCircle else Icons.Default.Error,
                                null, tint = if (result.success) Success400 else Error400, modifier = Modifier.size(16.dp)
                            )
                            Text(result.label, style = MaterialTheme.typography.labelLarge, color = Neutral100, fontWeight = FontWeight.SemiBold)
                        }
                        Text(result.smsPreview, style = MaterialTheme.typography.bodySmall, color = Neutral400, maxLines = 2)
                        if (result.details.isNotBlank()) {
                            Text(result.details, style = MaterialTheme.typography.labelSmall, color = if (result.success) Success400 else Error400)
                        }
                    }
                }
            }
        }
    }
}
