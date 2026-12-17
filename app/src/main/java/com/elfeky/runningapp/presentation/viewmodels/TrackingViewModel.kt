package com.elfeky.runningapp.presentation.viewmodels

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.location.Location
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elfeky.runningapp.data.db.Run
import com.elfeky.runningapp.domain.usecases.GetUserDataUseCase
import com.elfeky.runningapp.domain.usecases.InsertRunUseCase
import com.elfeky.runningapp.other.Constants.ACTION_PAUSE_SERVICE
import com.elfeky.runningapp.other.Constants.ACTION_START_OR_RESUME_SERVICE
import com.elfeky.runningapp.other.Constants.ACTION_STOP_SERVICE
import com.elfeky.runningapp.other.Resource
import com.elfeky.runningapp.services.TrackingService
import com.google.android.gms.maps.model.LatLng
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt
import androidx.core.graphics.scale

@HiltViewModel
class TrackingViewModel @Inject constructor(
    private val insertRunUseCase: InsertRunUseCase,
    private val getUserDataUseCase: GetUserDataUseCase
) : ViewModel() {

    val isTracking = TrackingService.isTracking
    val pathPoints = TrackingService.pathPoints
    val timeInMillis = TrackingService.timeInMillis
    val currentLocation = TrackingService.currentLocation

    private val _saveRunState = MutableStateFlow<Resource<Unit>?>(null)
    val saveRunState: StateFlow<Resource<Unit>?> = _saveRunState.asStateFlow()

    fun resetSaveRunState() {
        _saveRunState.value = null
    }

    fun sendCommandToService(context: Context, action: String) {
        Intent(context, TrackingService::class.java).also { intent ->
            intent.action = action
            context.startService(intent)
        }
    }

    fun startOrResumeService(context: Context) {
        sendCommandToService(context, ACTION_START_OR_RESUME_SERVICE)
    }

    fun pauseService(context: Context) {
        sendCommandToService(context, ACTION_PAUSE_SERVICE)
    }

    fun stopService(context: Context) {
        sendCommandToService(context, ACTION_STOP_SERVICE)
    }

    fun saveCompletedRun(bitmap: Bitmap?, pathPoints: List<List<LatLng>>, timeInMillis: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val distanceInMeters = calculateTotalDistance(pathPoints).toInt()
            val speedInKmh = if (timeInMillis > 0L) {
                val rawSpeed = (distanceInMeters / 1000f) / (timeInMillis / 1000f / 3600f)
                (rawSpeed * 100).roundToInt() / 100f
            } else {
                0f
            }
            val userData = getUserDataUseCase()
            val calories = ((distanceInMeters / 1000f) * userData.weight).toInt()
            val finishTimestamp = System.currentTimeMillis()

            val scaledBitmap = bitmap?.let { bmp ->
                val maxDimension = 400
                if (bmp.width > maxDimension || bmp.height > maxDimension) {
                    val aspectRatio = bmp.width.toFloat() / bmp.height.toFloat()
                    val width = if (aspectRatio > 1) maxDimension else (maxDimension * aspectRatio).toInt()
                    val height = if (aspectRatio > 1) (maxDimension / aspectRatio).toInt() else maxDimension
                    bmp.scale(width, height)
                } else {
                    bmp
                }
            }

            val run = Run(
                img = scaledBitmap,
                timestamp = finishTimestamp,
                avgSpeedInKMH = speedInKmh,
                distanceInMeters = distanceInMeters,
                timeInMillis = timeInMillis,
                caloriesBurned = calories
            )
            insertRunUseCase(run).collect { result ->
                _saveRunState.value = result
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
}
