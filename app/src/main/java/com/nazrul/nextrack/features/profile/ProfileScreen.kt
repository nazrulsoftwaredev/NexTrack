package com.nazrul.nextrack.features.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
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

    Column(
        Modifier.fillMaxSize().background(colors.background).padding(horizontal = 24.dp).padding(bottom = 90.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))

        // Avatar
        Box(
            Modifier.size(100.dp).clip(CircleShape).background(Neutral750),
            contentAlignment = Alignment.Center
        ) {
            val initials = uiState.displayName.take(2).uppercase()
            if (initials.isNotBlank()) {
                Text(initials, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Primary400)
            } else {
                Icon(Icons.Default.Person, null, tint = Neutral400, modifier = Modifier.size(48.dp))
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(uiState.email, color = Neutral400, fontSize = 14.sp)
        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = uiState.displayName,
            onValueChange = { viewModel.updateName(it) },
            label = { Text("Display Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Primary500, unfocusedBorderColor = Neutral600,
                focusedLabelColor = Primary400, unfocusedLabelColor = Neutral400,
                cursorColor = Primary500, focusedTextColor = Neutral100, unfocusedTextColor = Neutral200
            )
        )

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); viewModel.saveName() },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Primary500),
            enabled = !uiState.isSaving
        ) {
            if (uiState.isSaving) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            else Text("Save Name", fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.weight(1f))

        OutlinedButton(
            onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); showDeleteConfirm = true },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Error500),
            border = ButtonDefaults.outlinedButtonBorder(true).copy(brush = androidx.compose.ui.graphics.SolidColor(Error500)),
            enabled = !uiState.isDeleting && !uiState.isSaving
        ) {
            if (uiState.isDeleting) {
                CircularProgressIndicator(Modifier.size(20.dp), color = Error500, strokeWidth = 2.dp)
            } else {
                Icon(Icons.Default.DeleteForever, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Delete Account", fontWeight = FontWeight.SemiBold)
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
