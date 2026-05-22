package com.nazrul.nextrack.features.profile

import android.app.Activity
import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.nazrul.nextrack.core.ui.components.DeleteConfirmDialog
import com.nazrul.nextrack.core.ui.components.StaggeredEntrance
import com.nazrul.nextrack.core.ui.components.ToastChannel
import com.nazrul.nextrack.core.ui.theme.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import timber.log.Timber
import java.util.UUID

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = hiltViewModel(),
    onAccountDeleted: () -> Unit = {},
    onBack: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showContent by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { showContent = true }

    // Trigger Google sign-in for re-authentication when needed
    LaunchedEffect(uiState.needsReAuth) {
        if (!uiState.needsReAuth) return@LaunchedEffect
        try {
            val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            val webClientId = if (resId != 0) context.getString(resId)
                else "152071162346-0beusju769cnl7ng56h3i98f4td5qbhj.apps.googleusercontent.com"

            val credentialManager = CredentialManager.create(context)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .setNonce(UUID.randomUUID().toString())
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(context as Activity, request)
            val googleIdToken = GoogleIdTokenCredential.createFrom(result.credential.data)
            viewModel.completeDeleteWithReauth(googleIdToken.idToken)
        } catch (e: GetCredentialCancellationException) {
            Timber.d("Re-auth cancelled by user")
            viewModel.cancelReAuth()
        } catch (e: Exception) {
            Timber.e(e, "Re-auth failed")
            ToastChannel.error("Re-authentication failed: ${e.message}")
            viewModel.cancelReAuth()
        }
    }

    Column(
        Modifier.fillMaxSize().background(colors.background).verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.screenPadding).padding(bottom = 120.dp)
    ) {
        Spacer(Modifier.height(spacing.xxl))

        // Profile header card
        StaggeredEntrance(visible = showContent, index = 0) {
            Surface(
                shape = RoundedCornerShape(radius.xl),
                color = colors.surfaceVariant,
            ) {
                Column(Modifier.fillMaxWidth().padding(spacing.xxl), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (uiState.photoUrl != null) {
                        AsyncImage(
                            model = uiState.photoUrl,
                            contentDescription = "Profile photo",
                            modifier = Modifier.size(80.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(Modifier.size(80.dp).clip(CircleShape).background(colors.primary.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                            val initials = uiState.displayName.take(2).uppercase()
                            if (initials.isNotBlank()) {
                                Text(initials, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = colors.primary)
                            } else {
                                Icon(Icons.Default.Person, null, tint = colors.textSecondary, modifier = Modifier.size(32.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(spacing.md))
                    Text(uiState.displayName.ifBlank { "User" }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    Text(uiState.email, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                }
            }
        }

        Spacer(Modifier.height(spacing.xxl))

        // Account section
        StaggeredEntrance(visible = showContent, index = 1) {
            SettingsSection(title = "ACCOUNT") {
                SettingsItem(
                    icon = Icons.Default.Badge,
                    title = "Display Name",
                    subtitle = uiState.displayName.ifBlank { "Not set" },
                    onClick = {}
                )

                SettingsItem(
                    icon = Icons.Default.Email,
                    title = "Email",
                    subtitle = uiState.email.ifBlank { "Not linked" },
                    onClick = {}
                )

                SettingsItem(
                    icon = Icons.Default.Security,
                    title = "Authentication",
                    subtitle = "Google Sign-In",
                    onClick = {}
                )
            }
        }

        Spacer(Modifier.height(spacing.xl))

        // Danger zone
        StaggeredEntrance(visible = showContent, index = 2) {
            SettingsSection(title = "DANGER ZONE") {
                val dangerSpacing = NexTheme.spacing
                val dangerRadius = NexTheme.radius
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = dangerSpacing.lg, vertical = dangerSpacing.sm)
                        .clickable { haptic.performHapticFeedback(HapticFeedbackType.LongPress); showDeleteConfirm = true },
                    shape = RoundedCornerShape(dangerRadius.md),
                    color = colors.error.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, colors.error.copy(alpha = 0.12f))
                ) {
                    Row(Modifier.padding(dangerSpacing.lg), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dangerSpacing.md)) {
                        Box(Modifier.size(36.dp).clip(CircleShape).background(colors.error.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.DeleteForever, null, tint = colors.error, modifier = Modifier.size(18.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Delete Account", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.error)
                            Text("Permanently remove all data and sign out", style = MaterialTheme.typography.labelSmall, color = colors.error.copy(alpha = 0.7f))
                        }
                        Icon(Icons.Default.ChevronRight, null, tint = colors.error.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        DeleteConfirmDialog(
            title = "Delete Account?",
            message = "This will permanently delete your account and all data. This cannot be undone.",
            onConfirm = { showDeleteConfirm = false; viewModel.deleteAccount(onAccountDeleted) },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius
    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Text(
            title,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp
        )
        Surface(
            shape = RoundedCornerShape(radius.lg),
            color = colors.surface,
        ) {
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), content = content)
        }
    }
}

@Composable
private fun SettingsItem(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val colors = NexTheme.colors
    val spacing = NexTheme.spacing
    val radius = NexTheme.radius
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = spacing.lg, vertical = spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(radius.md)).background(colors.primary.copy(alpha = 0.06f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
        }
        Icon(Icons.Default.ChevronRight, null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
    }
}
