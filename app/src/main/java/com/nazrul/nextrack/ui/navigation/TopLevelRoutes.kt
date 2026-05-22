package com.nazrul.nextrack.ui.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import com.nazrul.nextrack.navigation.Screen
import com.nazrul.nextrack.navigation.bottomNavItems
import com.nazrul.nextrack.navigation.profileHubItems

data class NavigationItem(
    val route: String,
    val icon: ImageVector,
    val title: String
)

val topLevelRoutes = (bottomNavItems + profileHubItems).map { it.route }.toSet()

val bottomNavigationItems = bottomNavItems.map { 
    NavigationItem(it.route, it.icon, it.title)
}

val profileHubNavigationItems = profileHubItems.map {
    NavigationItem(it.route, it.icon, it.title)
}
