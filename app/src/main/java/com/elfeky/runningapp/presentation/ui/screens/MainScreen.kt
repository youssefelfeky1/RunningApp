package com.elfeky.runningapp.presentation.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.elfeky.runningapp.presentation.ui.navigation.Screen
import com.elfeky.runningapp.presentation.ui.navigation.bottomNavItems
import com.elfeky.runningapp.presentation.viewmodels.MainViewModel

@Composable
fun MainScreen(
    mainViewModel: MainViewModel = hiltViewModel(),
    navigateToTracking: Boolean = false,
    onNavigatedToTracking: () -> Unit = {}
) {
    val initialScreen: Screen = if (mainViewModel.isFirstTimeSetup) {
        Screen.Setup
    } else {
        Screen.Run
    }

    val backStack = rememberNavBackStack(initialScreen)

    LaunchedEffect(navigateToTracking) {
        if (navigateToTracking) {
            if (backStack.lastOrNull() !is Screen.Tracking) {
                backStack.removeAll { it is Screen.Tracking }
                backStack.add(Screen.Tracking)
            }
            onNavigatedToTracking()
        }
    }

    val currentScreen = backStack.lastOrNull() ?: initialScreen

    val isBottomBarVisible = (currentScreen is Screen.Run) ||
            (currentScreen is Screen.Statistics) ||
            (currentScreen is Screen.Settings)

    Scaffold(
        bottomBar = {
            if (isBottomBarVisible) {
                NavigationBar {
                    bottomNavItems.forEach { (name, route, icon) ->
                        val selected = currentScreen == route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    while (backStack.isNotEmpty() && backStack.last() !is Screen.Setup) {
                                        backStack.removeAt(backStack.lastIndex)
                                    }
                                    backStack.add(route)
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = name,
                                )
                            },
                            label = { Text(name) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavDisplay(
            backStack = backStack,
            modifier = Modifier.padding(innerPadding),
            onBack = {
                if (backStack.size > 1) {
                    backStack.removeAt(backStack.lastIndex)
                }
            },
            entryProvider = { key ->
                when (key) {
                    is Screen.Setup -> NavEntry(key) {
                        SetupScreen(
                            onNavigateToRun = {
                                backStack.clear()
                                backStack.add(Screen.Run)
                            },
                        )
                    }

                    is Screen.Run -> NavEntry(key) {
                        RunScreen(
                            onNavigateToTracking = {
                                backStack.add(Screen.Tracking)
                            },
                        )
                    }

                    is Screen.Statistics -> NavEntry(key) {
                        StatisticsScreen()
                    }

                    is Screen.Settings -> NavEntry(key) {
                        SettingsScreen()
                    }

                    is Screen.Tracking -> NavEntry(key) {
                        TrackingScreen(
                            onNavigateBack = {
                                if (backStack.size > 1) {
                                    backStack.removeAt(backStack.lastIndex)
                                }
                            },
                        )
                    }

                    else -> NavEntry(key) {
                        RunScreen(
                            onNavigateToTracking = {
                                backStack.add(Screen.Tracking)
                            },
                        )
                    }
                }
            },
        )
    }
}
