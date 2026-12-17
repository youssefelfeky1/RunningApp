package com.elfeky.runningapp.presentation.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.location.Location
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elfeky.runningapp.other.Resource
import com.elfeky.runningapp.presentation.viewmodels.TrackingViewModel
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap as GmsGoogleMap
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapEffect
import com.google.maps.android.compose.MapsComposeExperimentalApi
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.TimeUnit

@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class, MapsComposeExperimentalApi::class)
@Composable
fun TrackingScreen(
    onNavigateBack: () -> Unit,
    viewModel: TrackingViewModel = hiltViewModel(),
) {
    val context = LocalContext.current

    val isTracking by viewModel.isTracking.collectAsStateWithLifecycle()
    val pathPoints by viewModel.pathPoints.collectAsStateWithLifecycle()
    val timeInMillis by viewModel.timeInMillis.collectAsStateWithLifecycle()
    val currentLocation by viewModel.currentLocation.collectAsStateWithLifecycle()
    val saveRunState by viewModel.saveRunState.collectAsStateWithLifecycle()

    var googleMapRef by remember { mutableStateOf<GmsGoogleMap?>(null) }

    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(saveRunState) {
        if (saveRunState is Resource.Success) {
            viewModel.resetSaveRunState()
            onNavigateBack()
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(30.04442, 31.23571), 10f)
    }

    // Acquire current location initially if no location is available yet
    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }
    LaunchedEffect(Unit) {
        viewModel.resetSaveRunState()
        if (currentLocation == null) {
            val tokenSource = CancellationTokenSource()
            fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                tokenSource.token
            ).addOnSuccessListener { location ->
                location?.let {
                    val target = LatLng(it.latitude, it.longitude)
                    cameraPositionState.position = CameraPosition.fromLatLngZoom(target, 16f)
                }
            }
        }
    }

    // Move camera to user's latest location when updating
    LaunchedEffect(currentLocation) {
        currentLocation?.let { latLng ->
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(latLng, 16f),
                1000
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tracking Run") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState
            ) {
                MapEffect(Unit) { googleMap ->
                    googleMapRef = googleMap
                }
                pathPoints.forEach { polyline ->
                    if (polyline.size > 1) {
                        Polyline(
                            points = polyline,
                            color = Color.Red,
                            width = 12f
                        )
                    }
                }

                currentLocation?.let { pos ->
                    Marker(
                        state = rememberUpdatedMarkerState(position = pos),
                        draggable = false,
                        title = "Current Position"
                    )
                }
            }

            // Metrics overlay card at top
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .align(Alignment.TopCenter),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = getFormattedStopWatchTime(timeInMillis),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        val distanceInMeters = calculateTotalDistance(pathPoints)
                        val formattedDistance = if (distanceInMeters >= 1000) {
                            String.format(Locale.US, "%.2f km", distanceInMeters / 1000f)
                        } else {
                            String.format(Locale.US, "%d m", distanceInMeters.toInt())
                        }

                        val speedInKmh = if (timeInMillis > 0) {
                            (distanceInMeters / 1000f) / (timeInMillis / 1000f / 3600f)
                        } else {
                            0f
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Distance",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formattedDistance,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Avg Speed",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = String.format(Locale.US, "%.2f km/h", speedInKmh),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Action control buttons at bottom
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
                    .align(Alignment.BottomCenter),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isTracking && timeInMillis == 0L) {
                    // Start Button
                    Button(
                        onClick = { viewModel.startOrResumeService(context) },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth(0.6f)
                            .height(56.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Start Tracking"
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Start Run", fontSize = 18.sp)
                    }
                } else if (isTracking) {
                    // Pause Button
                    Button(
                        onClick = { viewModel.pauseService(context) },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth(0.6f)
                            .height(56.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Pause,
                            contentDescription = "Pause Tracking"
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Pause Run", fontSize = 18.sp)
                    }
                } else if (timeInMillis > 0L) {
                    // Resume Button
                    Button(
                        onClick = { viewModel.startOrResumeService(context) },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Resume Tracking"
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Resume", fontSize = 16.sp)
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    // Stop / Finish Button
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                val map = googleMapRef
                                fun saveRun(bitmap: Bitmap?) {
                                    viewModel.saveCompletedRun(bitmap, pathPoints, timeInMillis)
                                    viewModel.stopService(context)
                                }

                                if (map != null && pathPoints.any { it.isNotEmpty() }) {
                                    val boundsBuilder = LatLngBounds.Builder()
                                    var hasPoints = false
                                    for (polyline in pathPoints) {
                                        for (pos in polyline) {
                                            boundsBuilder.include(pos)
                                            hasPoints = true
                                        }
                                    }
                                    if (hasPoints) {
                                        try {
                                            val bounds = boundsBuilder.build()
                                            if (bounds.northeast == bounds.southwest) {
                                                map.moveCamera(CameraUpdateFactory.newLatLngZoom(bounds.northeast, 16f))
                                            } else {
                                                map.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, 100))
                                            }
                                            map.snapshot { bitmap ->
                                                saveRun(bitmap)
                                            }
                                        } catch (e: Exception) {
                                            saveRun(null)
                                        }
                                    } else {
                                        saveRun(null)
                                    }
                                } else {
                                    saveRun(null)
                                }
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = "Stop Tracking"
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Finish", fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

private fun calculatePolylineLength(polyline: List<LatLng>): Float {
    var distance = 0f
    for (i in 0 until polyline.size - 1) {
        val pos1 = polyline[i]
        val pos2 = polyline[i + 1]
        val result = FloatArray(1)
        Location.distanceBetween(
            pos1.latitude, pos1.longitude,
            pos2.latitude, pos2.longitude,
            result
        )
        distance += result[0]
    }
    return distance
}

private fun calculateTotalDistance(pathPoints: List<List<LatLng>>): Float {
    return pathPoints.sumOf { calculatePolylineLength(it).toDouble() }.toFloat()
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
