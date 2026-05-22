package com.nazrul.nextrack.features.settings.smstest

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.launch
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.core.ui.components.AppButton
import com.nazrul.nextrack.core.ui.components.textField.AppTextField
import com.nazrul.nextrack.core.ui.components.NexTrackScaffold
import com.nazrul.nextrack.core.ui.theme.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SmsTestScreen(
    onBack: () -> Unit,
    viewModel: SmsTestViewModel = hiltViewModel()
) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    val results by viewModel.results.collectAsStateWithLifecycle()
    val isRunning by viewModel.isRunning.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    var customSms by remember { mutableStateOf("") }
    var customSender by remember { mutableStateOf("16216") }
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    NexTrackScaffold(
        topBar = {
            AppTopBar(
                title = "SMS Test Lab",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
                    }
                },
                actions = {
                    if (results.isNotEmpty()) {
                        IconButton(onClick = {
                            val text = results.joinToString("\n\n") { "${it.label}\n${it.smsPreview}\n${it.details}\nDEBUG: ${it.debug}" }
                            scope.launch { clipboard.setClipEntry(androidx.compose.ui.platform.ClipEntry(android.content.ClipData.newPlainText("SMS Results", text))) }
                        }) {
                            Icon(Icons.Default.ContentCopy, "Copy results", tint = colors.textSecondary)
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = NexTheme.spacing.screenPadding, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            // Stats bar
            if (stats.total > 0) {
                item {
                    Surface(shape = RoundedCornerShape(radius.md), color = colors.surface) {
                        Row(Modifier.fillMaxWidth().padding(spacing.lg), horizontalArrangement = Arrangement.SpaceEvenly) {
                            StatChip("Total", stats.total.toString(), colors.textPrimary)
                            StatChip("Passed", stats.passed.toString(), colors.success)
                            StatChip("Failed", stats.failed.toString(), colors.error)
                            StatChip("Filtered", stats.filtered.toString(), colors.accent)
                        }
                    }
                }
            }

            // Run All button
            item {
                AppButton(
                    onClick = { viewModel.runAllTests() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isRunning,
                    containerColor = colors.primary
                ) {
                    if (isRunning) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    else { Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(spacing.sm)); Text("Run All Provider Tests (27)") }
                }
            }

            // Per-provider buttons
            item {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.sm), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    ProviderChip("bKash", "7 tests", colors.primary, isRunning) { viewModel.runProviderTest("bKash") }
                    ProviderChip("Nagad", "5 tests", colors.accent, isRunning) { viewModel.runProviderTest("Nagad") }
                    ProviderChip("DBBL", "7 tests", colors.success, isRunning) { viewModel.runProviderTest("DBBL") }
                    ProviderChip("BRAC", "4 tests", colors.warning, isRunning) { viewModel.runProviderTest("BRAC") }
                    ProviderChip("OTP/Promo", "4 tests", colors.error, isRunning) { viewModel.runProviderTest("OTP") }
                    ProviderChip("Inbox", "Real SMS", colors.textSecondary, isRunning) { viewModel.runInboxScan() }
                }
            }

            // Custom SMS test
            item {
                Surface(shape = RoundedCornerShape(radius.md), color = colors.surface) {
                    Column(Modifier.padding(spacing.md)) {
                        Text("Custom SMS Test", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(spacing.sm))
                        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            AppTextField(
                                value = customSender,
                                onValueChange = { customSender = it },
                                modifier = Modifier.width(100.dp),
                                label = "Sender",
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = customSms,
                                onValueChange = { customSms = it },
                                modifier = Modifier.weight(1f),
                                placeholder = { Text("Paste SMS body...", color = colors.textMuted) },
                                minLines = 2, maxLines = 4,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.primary, unfocusedBorderColor = colors.border,
                                    cursorColor = colors.primary, focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary
                                ),
                                shape = RoundedCornerShape(radius.sm)
                            )
                        }
                        Spacer(Modifier.height(spacing.sm))
                        AppButton(
                            onClick = { viewModel.testCustomSms(customSms, customSender) },
                            enabled = customSms.isNotBlank() && !isRunning,
                            containerColor = colors.success,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Icon(Icons.Default.Science, null, Modifier.size(16.dp)); Spacer(Modifier.width(spacing.sm)); Text("Parse")
                        }
                    }
                }
            }

            // Results
            if (results.isNotEmpty()) {
                item {
                    Text("Results (${results.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                }
            }

            items(results) { result ->
                ResultCard(result)
            }

            item { Spacer(Modifier.height(100.dp)) }
        }
    }
}

@Composable
private fun ResultCard(result: SmsTestResult) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius

    var showDebug by remember { mutableStateOf(false) }
    val borderColor = when {
        result.label.startsWith("⊘") -> colors.accent.copy(alpha = 0.3f)
        result.success -> colors.success.copy(alpha = 0.3f)
        else -> colors.error.copy(alpha = 0.3f)
    }
    val iconTint = when {
        result.label.startsWith("⊘") -> colors.accent
        result.success -> colors.success
        else -> colors.error
    }

    Surface(
        shape = RoundedCornerShape(radius.md),
        color = colors.surface,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.animateContentSize()
    ) {
        Column(Modifier.clickable { showDebug = !showDebug }.padding(spacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    when {
                        result.label.startsWith("⊘") -> Icons.Default.FilterAlt
                        result.success -> Icons.Default.CheckCircle
                        else -> Icons.Default.Cancel
                    },
                    null, tint = iconTint, modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(spacing.sm))
                Text(result.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = iconTint, modifier = Modifier.weight(1f))
                Icon(
                    if (showDebug) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    "Toggle debug", tint = colors.textMuted, modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.height(spacing.xs))
            Text(result.smsPreview, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 2)
            Spacer(Modifier.height(spacing.xs))
            Text(result.details, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)

            // Debug panel
            if (showDebug && result.debug.isNotBlank()) {
                Spacer(Modifier.height(spacing.sm))
                Surface(shape = RoundedCornerShape(radius.sm), color = colors.background.copy(alpha = 0.6f)) {
                    Text(
                        result.debug,
                        modifier = Modifier.padding(spacing.sm),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                        color = colors.accent
                    )
                }
            }
        }
    }
}

@Composable
private fun ProviderChip(label: String, subtitle: String, color: Color, disabled: Boolean, onClick: () -> Unit) {
    val radius = NexTheme.radius
    val spacing = NexTheme.spacing

    OutlinedButton(
        onClick = onClick,
        enabled = !disabled,
        shape = RoundedCornerShape(radius.md),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        contentPadding = PaddingValues(horizontal = spacing.md, vertical = spacing.sm),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = color.copy(alpha = 0.7f), fontSize = 9.sp)
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, color: Color) {
    val colors = NexTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
    }
}
