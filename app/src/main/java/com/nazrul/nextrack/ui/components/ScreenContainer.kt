package com.nazrul.nextrack.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.nazrul.nextrack.core.ui.components.AppTopBar
import com.nazrul.nextrack.ui.shell.AppShellState

@Composable
fun ScreenContainer(
    title: String,
    subtitle: String? = null,
    shellState: AppShellState,
    @Suppress("UNUSED_PARAMETER") showSearch: Boolean = false,
    navigationIcon: @Composable (() -> Unit)? = null,
    actions: @Composable (RowScope.() -> Unit) = {},
    content: @Composable () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        AppTopBar(
            title = title,
            subtitle = subtitle,
            userInitials = shellState.userInitials,
            userPhotoUrl = shellState.userPhotoUrl,
            onProfileClick = shellState.onProfileClick,
            navigationIcon = navigationIcon,
            actions = actions
        )
        content()
    }
}
