package com.elfeky.runningapp.presentation

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.elfeky.runningapp.other.Constants.ACTION_SHOW_TRACKING_SCREEN
import com.elfeky.runningapp.presentation.ui.screens.MainScreen
import com.elfeky.runningapp.presentation.ui.theme.RunningAppTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private var navigateToTracking by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        navigateToTracking = intent?.action == ACTION_SHOW_TRACKING_SCREEN

        setContent {
            RunningAppTheme {
                MainScreen(
                    navigateToTracking = navigateToTracking,
                    onNavigatedToTracking = { navigateToTracking = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == ACTION_SHOW_TRACKING_SCREEN) {
            navigateToTracking = true
        }
    }
}
