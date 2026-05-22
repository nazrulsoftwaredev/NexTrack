package com.nazrul.nextrack.ui.shell

import androidx.compose.runtime.Stable

@Stable
data class AppShellState(
    val userInitials: String = "U",
    val userPhotoUrl: String? = null,
    val onProfileClick: () -> Unit = {}
)
