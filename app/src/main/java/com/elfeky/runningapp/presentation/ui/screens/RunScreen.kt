package com.elfeky.runningapp.presentation.ui.screens

import android.Manifest
import android.app.Activity
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.elfeky.runningapp.other.PermissionUtils
import com.elfeky.runningapp.presentation.viewmodels.MainViewModel

@Composable
fun RunScreen(
    onNavigateToTracking: () -> Unit,
    viewModel: MainViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val activity = context as? Activity

    // Permission dialog state management
    var showForegroundRationaleDialog by remember { mutableStateOf(false) }
    var showForegroundPermanentlyDeniedDialog by remember { mutableStateOf(false) }
    var showBackgroundRationaleDialog by remember { mutableStateOf(false) }
    var showBackgroundDeniedDialog by remember { mutableStateOf(false) }

    // Background location permission launcher (ACCESS_BACKGROUND_LOCATION)
    val backgroundPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        if (isGranted) {
            onNavigateToTracking()
        } else {
            showBackgroundDeniedDialog = true
        }
    }

    // Function to handle background location check and launch
    fun checkAndRequestBackgroundLocation() {
        if (PermissionUtils.hasBackgroundLocationPermission(context)) {
            onNavigateToTracking()
        } else {
            showBackgroundRationaleDialog = true
        }
    }

    val permissionsToRequest = remember {
        mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }

    // Foreground location permissions launcher (ACCESS_FINE_LOCATION & ACCESS_COARSE_LOCATION & POST_NOTIFICATIONS)
    val foregroundPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false

        if (fineGranted || coarseGranted) {
            checkAndRequestBackgroundLocation()
        } else {
            val shouldShowRationale = activity?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(
                    it,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                ) || ActivityCompat.shouldShowRequestPermissionRationale(
                    it,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            } ?: false

            if (shouldShowRationale) {
                showForegroundRationaleDialog = true
            } else {
                showForegroundPermanentlyDeniedDialog = true
            }
        }
    }

    // Handles user clicking the FAB to start tracking
    fun onStartRunClicked() {
        if (!PermissionUtils.hasForegroundLocationPermission(context) || !PermissionUtils.hasNotificationPermission(context)) {
            foregroundPermissionLauncher.launch(permissionsToRequest)
        } else if (!PermissionUtils.hasBackgroundLocationPermission(context)) {
            checkAndRequestBackgroundLocation()
        } else {
            onNavigateToTracking()
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = ::onStartRunClicked) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Start Tracking",
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Run Screen",
                style = MaterialTheme.typography.headlineMedium,
            )
        }

        // 1. Foreground Location Permission Rationale Dialog (after single denial)
        if (showForegroundRationaleDialog) {
            AlertDialog(
                onDismissRequest = { showForegroundRationaleDialog = false },
                title = { Text(text = "Location Permission Required") },
                text = {
                    Text(
                        text = "RunningApp needs access to your location to track your runs and plot your route on the map.",
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showForegroundRationaleDialog = false
                            foregroundPermissionLauncher.launch(permissionsToRequest)
                        },
                    ) {
                        Text(text = "Grant Permission")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showForegroundRationaleDialog = false }) {
                        Text(text = "Cancel")
                    }
                },
            )
        }

        // 2. Foreground Location Permission Permanently Denied Dialog
        if (showForegroundPermanentlyDeniedDialog) {
            AlertDialog(
                onDismissRequest = { showForegroundPermanentlyDeniedDialog = false },
                title = { Text(text = "Location Permission Denied") },
                text = {
                    Text(
                        text = "Location permission is required to track runs. Please enable location permission in App Settings.",
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showForegroundPermanentlyDeniedDialog = false
                            PermissionUtils.openAppSettings(context)
                        },
                    ) {
                        Text(text = "Open Settings")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showForegroundPermanentlyDeniedDialog = false }) {
                        Text(text = "Cancel")
                    }
                },
            )
        }

        // 3. Background Location Permission Rationale Dialog (Android 10+ / API 29+)
        if (showBackgroundRationaleDialog) {
            AlertDialog(
                onDismissRequest = { showBackgroundRationaleDialog = false },
                title = { Text(text = "Background Location Required") },
                text = {
                    Text(
                        text = "To track your run continuously when your screen is off or while using other apps, RunningApp needs background location permission.\n\nPlease select 'Allow all the time' in permission settings.",
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showBackgroundRationaleDialog = false
                            backgroundPermissionLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                        },
                    ) {
                        Text(text = "Continue")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showBackgroundRationaleDialog = false
                            onNavigateToTracking()
                        },
                    ) {
                        Text(text = "Foreground Only")
                    }
                },
            )
        }

        // 4. Background Location Permission Denied Dialog
        if (showBackgroundDeniedDialog) {
            AlertDialog(
                onDismissRequest = { showBackgroundDeniedDialog = false },
                title = { Text(text = "Background Location Denied") },
                text = {
                    Text(
                        text = "Without background location permission, run tracking may pause when the screen turns off.\n\nWould you like to track in foreground only or open settings to grant background location?",
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showBackgroundDeniedDialog = false
                            onNavigateToTracking()
                        },
                    ) {
                        Text(text = "Continue Foreground")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showBackgroundDeniedDialog = false
                            PermissionUtils.openAppSettings(context)
                        },
                    ) {
                        Text(text = "Open Settings")
                    }
                },
            )
        }
    }
}
