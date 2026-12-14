package com.elfeky.runningapp.presentation.viewmodels

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elfeky.runningapp.data.db.Run
import com.elfeky.runningapp.domain.usecases.InsertRunUseCase
import com.elfeky.runningapp.other.Constants.ACTION_PAUSE_SERVICE
import com.elfeky.runningapp.other.Constants.ACTION_START_OR_RESUME_SERVICE
import com.elfeky.runningapp.other.Constants.ACTION_STOP_SERVICE
import com.elfeky.runningapp.other.Resource
import com.elfeky.runningapp.services.TrackingService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TrackingViewModel @Inject constructor(
    private val insertRunUseCase: InsertRunUseCase
) : ViewModel() {

    val isTracking = TrackingService.isTracking
    val pathPoints = TrackingService.pathPoints
    val timeInMillis = TrackingService.timeInMillis
    val currentLocation = TrackingService.currentLocation

    private val _saveRunState = MutableStateFlow<Resource<Unit>?>(null)
    val saveRunState: StateFlow<Resource<Unit>?> = _saveRunState.asStateFlow()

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

    fun insertRun(run: Run) {
        viewModelScope.launch {
            insertRunUseCase(run).collect { result ->
                _saveRunState.value = result
            }
        }
    }
}
