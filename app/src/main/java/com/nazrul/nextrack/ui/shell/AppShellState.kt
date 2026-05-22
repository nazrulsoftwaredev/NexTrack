package com.nazrul.nextrack.ui.shell

import androidx.compose.runtime.Stable

@Stable
data class AppShellState(
    val searchActive: Boolean = false,
    val searchQuery: String = "",
    val searchHint: String = "Search...",
    val userInitials: String = "U",
    val userPhotoUrl: String? = null,
    val onSearchToggle: () -> Unit = {},
    val onSearchQueryChange: (String) -> Unit = {},
    val onProfileClick: () -> Unit = {}
)
