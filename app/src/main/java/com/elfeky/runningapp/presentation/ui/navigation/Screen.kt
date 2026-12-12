package com.elfeky.runningapp.presentation.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

sealed interface Screen : NavKey {
    @Serializable
    data object Setup : Screen

    @Serializable
    data object Run : Screen

    @Serializable
    data object Statistics : Screen

    @Serializable
    data object Settings : Screen

    @Serializable
    data object Tracking : Screen
}
