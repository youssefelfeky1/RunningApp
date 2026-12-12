package com.elfeky.runningapp.presentation.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

data class BottomNavItem(
    val name: String,
    val route: Screen,
    val icon: ImageVector
)

val bottomNavItems = listOf(
    BottomNavItem(
        name = "Your Runs",
        route = Screen.Run,
        icon = Icons.AutoMirrored.Filled.DirectionsRun
    ),
    BottomNavItem(
        name = "Statistics",
        route = Screen.Statistics,
        icon = Icons.Default.BarChart
    ),
    BottomNavItem(
        name = "Settings",
        route = Screen.Settings,
        icon = Icons.Default.Settings
    )
)
