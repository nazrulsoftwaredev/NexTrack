package com.nazrul.nextrack.features.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nazrul.nextrack.core.ui.components.StaggeredEntrance
import com.nazrul.nextrack.core.ui.theme.*

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = hiltViewModel(),
    onAccountDeleted: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val colors = NexTheme.colors
    val haptic = LocalHapticFeedback.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showContent by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { showContent = true }

    Column(
        Modifier.fillMaxSize().background(colors.background).verticalScroll(rememberScrollState())
            .padding(horizontal = NexTheme.spacing.screenPadding).padding(bottom = 120.dp)
    ) {
        Spacer(Modifier.height(NexTheme.spacing.xxl))

        // Profile header
        StaggeredEntrance(visible = showContent, index = 0) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(80.dp).clip(CircleShape).background(Primary500.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                    val initials = uiState.displayName.take(2).uppercase()
                    if (initials.isNotBlank()) {
                        Text(initials, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Primary400)
                    } else {
                        Icon(Icons.Default.Person, null, tint = Neutral400, modifier = Modifier.size(36.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(uiState.displayName.ifBlank { "User" }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                Text(uiState.email, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
            }
        }

        Spacer(Modifier.height(NexTheme.spacing.xxl))

        // Account section
        StaggeredEntrance(visible = showContent, index = 1) {
            SettingsSection(title = "Account") {
                SettingsItem(
                    icon = Icons.Default.Badge,
                    title = "Display Name",
                    subtitle = uiState.displayName.ifBlank { "Not set" },
                    onClick = {}
                )
                // Inline edit name
                var editName by remember { mutableStateOf(uiState.displayName) }
                LaunchedEffect(uiState.displayName) { editName = uiState.displayName }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it; viewModel.updateName(it) },
                        modifier = Modifier.weight(1f).height(52.dp),
                        singleLine = true,
                        placeholder = { Text("Enter name", color = Neutral500) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Primary500, unfocusedBorderColor = Neutral700,
                            cursorColor = Primary500, focusedTextColor = Neutral100, unfocusedTextColor = Neutral200
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); viewModel.saveName() },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Primary500),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        enabled = !uiState.isSaving
                    ) {
                        if (uiState.isSaving) CircularProgressIndicator(Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                        else Text("Save", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Spacer(Modifier.height(NexTheme.spacing.lg))

        // Danger zone
        StaggeredEntrance(visible = showContent, index = 2) {
            SettingsSection(title = "Danger Zone") {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                        .clickable { haptic.performHapticFeedback(HapticFeedbackType.LongPress); showDeleteConfirm = true },
                    shape = RoundedCornerShape(12.dp),
                    color = Error500.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, Error500.copy(alpha = 0.15f))
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Default.DeleteForever, null, tint = Error400, modifier = Modifier.size(20.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Delete Account", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = Error400)
                            Text("Permanently remove all data", style = MaterialTheme.typography.labelSmall, color = Error400.copy(alpha = 0.7f))
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        com.nazrul.nextrack.core.ui.components.DeleteConfirmDialog(
            title = "Delete Account?",
            message = "This will permanently delete your account and all data. This cannot be undone.",
            onConfirm = { showDeleteConfirm = false; viewModel.deleteAccount(onAccountDeleted) },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = NexTheme.colors.textMuted,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Surface(
            shape = RoundedCornerShape(NexTheme.radius.lg),
            color = NexTheme.colors.surface.copy(alpha = 0.3f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f))
        ) {
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), content = content)
        }
    }
}

@Composable
private fun SettingsItem(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = NexTheme.colors.textSecondary, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = NexTheme.colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = NexTheme.colors.textMuted)
        }
    }
}
