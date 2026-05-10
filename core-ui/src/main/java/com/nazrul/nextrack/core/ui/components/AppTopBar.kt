package com.nazrul.nextrack.core.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nazrul.nextrack.core.ui.theme.Background
import com.nazrul.nextrack.core.ui.theme.OnSurface
import com.nazrul.nextrack.core.ui.theme.Typography

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
    containerColor: Color = Color.Transparent,
    contentColor: Color = OnSurface,
    centerTitle: Boolean = false
) {
    CenterAlignedTopAppBar(
        title = {
            Box(modifier = androidx.compose.ui.Modifier.fillMaxWidth()) {
                val alignment = if (centerTitle) Alignment.Center else Alignment.CenterStart
                Text(
                    text = title,
                    style = if (centerTitle) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                    color = contentColor,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp,
                    modifier = androidx.compose.ui.Modifier.align(alignment)
                )
            }
        },
        navigationIcon = navigationIcon,
        actions = actions,
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = containerColor,
            scrolledContainerColor = Background.copy(alpha = 0.95f),
            titleContentColor = contentColor,
            navigationIconContentColor = contentColor,
            actionIconContentColor = contentColor
        ),
        scrollBehavior = scrollBehavior
    )
}
