package com.elfeky.runningapp.presentation.ui.screens

import android.Manifest
import android.app.Activity
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elfeky.runningapp.data.db.Run
import com.elfeky.runningapp.other.PermissionUtils
import com.elfeky.runningapp.other.Resource
import com.elfeky.runningapp.other.SortType
import com.elfeky.runningapp.presentation.viewmodels.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun RunScreen(
    onNavigateToTracking: () -> Unit,
    viewModel: MainViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val activity = context as? Activity

    val runsState by viewModel.runsState.collectAsStateWithLifecycle()
    val currentSortType by viewModel.sortType.collectAsStateWithLifecycle()

    var isSortMenuExpanded by remember { mutableStateOf(false) }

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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            // Header Row with Sort Dropdown
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Runs",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )

                Box {
                    OutlinedButton(
                        onClick = { isSortMenuExpanded = true },
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = "Sort",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = currentSortType.toDisplayString())
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Dropdown",
                        )
                    }

                    DropdownMenu(
                        expanded = isSortMenuExpanded,
                        onDismissRequest = { isSortMenuExpanded = false },
                    ) {
                        SortType.entries.forEach { sortType ->
                            DropdownMenuItem(
                                text = { Text(sortType.toDisplayString()) },
                                onClick = {
                                    viewModel.sortRuns(sortType)
                                    isSortMenuExpanded = false
                                },
                            )
                        }
                    }
                }
            }

            // Runs List / Loading / Empty State
            when (val state = runsState) {
                is Resource.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                is Resource.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = state.message ?: "An unexpected error occurred",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }

                is Resource.Success -> {
                    val runs = state.data ?: emptyList()
                    if (runs.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "No runs recorded yet.\nTap + to start a run!",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(
                                items = runs,
                                key = { it.id ?: it.timestamp },
                            ) { run ->
                                RunItem(
                                    run = run,
                                    onDeleteClick = { viewModel.deleteRun(run) },
                                )
                            }
                        }
                    }
                }
            }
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

@Composable
fun RunItem(
    run: Run,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val bitmap = remember(run.img) { run.img?.asImageBitmap() }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "Run Route Map",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Map,
                        contentDescription = "No Map",
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val dateFormat = remember { SimpleDateFormat("dd.MM.yy", Locale.getDefault()) }
                    val dateString = remember(run.timestamp) { dateFormat.format(Date(run.timestamp)) }

                    Text(
                        text = dateString,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )

                    IconButton(
                        onClick = { showDeleteConfirmDialog = true },
                        modifier = Modifier.size(24.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Run",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val km = run.distanceInMeters / 1000f
                    val distanceText = String.format(Locale.US, "%.2f km", km)
                    RunStatItem(
                        icon = Icons.AutoMirrored.Filled.DirectionsRun,
                        label = "Distance",
                        value = distanceText,
                    )

                    val timeText = getFormattedStopWatchTime(run.timeInMillis)
                    RunStatItem(
                        icon = Icons.Default.Timer,
                        label = "Time",
                        value = timeText,
                    )

                    val speedText = String.format(Locale.US, "%.1f km/h", run.avgSpeedInKMH)
                    RunStatItem(
                        icon = Icons.Default.Speed,
                        label = "Avg Speed",
                        value = speedText,
                    )

                    val caloriesText = "${run.caloriesBurned} kcal"
                    RunStatItem(
                        icon = Icons.Default.LocalFireDepartment,
                        label = "Calories",
                        value = caloriesText,
                    )
                }
            }
        }
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text(text = "Delete Run") },
            text = { Text(text = "Are you sure you want to delete this run?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDeleteClick()
                    },
                ) {
                    Text(text = "Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(text = "Cancel")
                }
            },
        )
    }
}

@Composable
private fun RunStatItem(
    icon: ImageVector,
    label: String,
    value: String,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun SortType.toDisplayString(): String = when (this) {
    SortType.DATE -> "Date"
    SortType.RUNNING_TIME -> "Time"
    SortType.AVG_SPEED -> "Avg Speed"
    SortType.DISTANCE -> "Distance"
    SortType.CALORIES_BURNED -> "Calories Burned"
}

private fun getFormattedStopWatchTime(ms: Long): String {
    var milliseconds = ms
    val hours = TimeUnit.MILLISECONDS.toHours(milliseconds)
    milliseconds -= TimeUnit.HOURS.toMillis(hours)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(milliseconds)
    milliseconds -= TimeUnit.MINUTES.toMillis(minutes)
    val seconds = TimeUnit.MILLISECONDS.toSeconds(milliseconds)

    return if (hours > 0) {
        String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }
}
