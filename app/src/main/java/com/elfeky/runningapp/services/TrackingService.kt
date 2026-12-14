package com.elfeky.runningapp.services

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.HandlerThread
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.elfeky.runningapp.R
import com.elfeky.runningapp.other.Constants.ACTION_PAUSE_SERVICE
import com.elfeky.runningapp.other.Constants.ACTION_SHOW_TRACKING_SCREEN
import com.elfeky.runningapp.other.Constants.ACTION_START_OR_RESUME_SERVICE
import com.elfeky.runningapp.other.Constants.ACTION_STOP_SERVICE
import com.elfeky.runningapp.other.Constants.FASTEST_LOCATION_INTERVAL
import com.elfeky.runningapp.other.Constants.LOCATION_UPDATE_INTERVAL
import com.elfeky.runningapp.other.Constants.NOTIFICATION_CHANNEL_ID
import com.elfeky.runningapp.other.Constants.NOTIFICATION_CHANNEL_NAME
import com.elfeky.runningapp.other.Constants.NOTIFICATION_ID
import com.elfeky.runningapp.other.PermissionUtils
import com.elfeky.runningapp.presentation.MainActivity
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.Locale
import java.util.concurrent.TimeUnit

typealias Polyline = MutableList<LatLng>
typealias Polylines = MutableList<Polyline>

class TrackingService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Default + Job())
    private lateinit var locationHandlerThread: HandlerThread

    private var isFirstRun = true
    private var serviceKilled = false

    private lateinit var fusedLocationProviderClient: FusedLocationProviderClient
    private lateinit var notificationManager: NotificationManager
    private lateinit var curNotificationBuilder: NotificationCompat.Builder

    private var timeStarted = 0L
    private var lapTime = 0L
    private var totalTime = 0L
    private var lastSecondTimestamp = 0L
    private var isTimerEnabled = false

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            super.onLocationResult(result)
            if (_isTracking.value) {
                result.locations.forEach { location ->
                    addPathPoint(location)
                    Timber.d("NEW LOCATION ON THREAD [${Thread.currentThread().name}]: ${location.latitude}, ${location.longitude}")
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        postInitialValues()

        locationHandlerThread = HandlerThread("LocationTrackingThread").apply { start() }

        fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(this)
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        serviceScope.launch {
            _isTracking.collect { tracking ->
                updateLocationTracking(tracking)
                updateNotificationState(tracking)
            }
        }
    }

    private fun postInitialValues() {
        _isTracking.value = false
        _pathPoints.value = mutableListOf()
        _timeInMillis.value = 0L
        _currentLocation.value = null
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.action?.let { action ->
            when (action) {
                ACTION_START_OR_RESUME_SERVICE -> {
                    if (isFirstRun) {
                        startForegroundService()
                        isFirstRun = false
                        Timber.d("Started service for the first time")
                    } else {
                        Timber.d("Resuming service")
                        startTimer()
                    }
                }

                ACTION_PAUSE_SERVICE -> {
                    Timber.d("Paused service")
                    pauseService()
                }

                ACTION_STOP_SERVICE -> {
                    Timber.d("Stopped service")
                    killService()
                }
            }
        }
        return START_STICKY
    }

    private fun startTimer() {
        addEmptyPolyline()
        _isTracking.value = true
        timeStarted = System.currentTimeMillis()
        isTimerEnabled = true

        serviceScope.launch {
            while (_isTracking.value) {
                lapTime = System.currentTimeMillis() - timeStarted
                _timeInMillis.value = totalTime + lapTime
                if (_timeInMillis.value >= lastSecondTimestamp + 1000L) {
                    lastSecondTimestamp += 1000L
                }
                delay(50L)
            }
            totalTime += lapTime
        }
    }

    private fun pauseService() {
        _isTracking.value = false
        isTimerEnabled = false
    }

    private fun killService() {
        serviceKilled = true
        isFirstRun = true
        pauseService()
        postInitialValues()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    @SuppressLint("MissingPermission")
    private fun updateLocationTracking(isTracking: Boolean) {
        if (isTracking) {
            if (PermissionUtils.hasForegroundLocationPermission(this)) {
                val locationRequest = LocationRequest.Builder(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    LOCATION_UPDATE_INTERVAL
                )
                    .setMinUpdateIntervalMillis(FASTEST_LOCATION_INTERVAL)
                    .build()

                fusedLocationProviderClient.requestLocationUpdates(
                    locationRequest,
                    locationCallback,
                    locationHandlerThread.looper
                )
            }
        } else {
            fusedLocationProviderClient.removeLocationUpdates(locationCallback)
        }
    }

    private fun updateNotificationState(isTracking: Boolean) {
        if (::curNotificationBuilder.isInitialized) {
            val actionText = if (isTracking) "Pause" else "Resume"
            val pendingIntent = if (isTracking) {
                val pauseIntent = Intent(this, TrackingService::class.java).apply {
                    action = ACTION_PAUSE_SERVICE
                }
                PendingIntent.getService(
                    this,
                    1,
                    pauseIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            } else {
                val resumeIntent = Intent(this, TrackingService::class.java).apply {
                    action = ACTION_START_OR_RESUME_SERVICE
                }
                PendingIntent.getService(
                    this,
                    2,
                    resumeIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }

            curNotificationBuilder.clearActions()
            curNotificationBuilder.addAction(
                R.drawable.ic_launcher_foreground,
                actionText,
                pendingIntent
            )

            if (!serviceKilled) {
                notificationManager.notify(NOTIFICATION_ID, curNotificationBuilder.build())
            }
        }
    }

    private fun addDefaultPolylineSegment() {
        val currentPolylines = _pathPoints.value.toMutableList()
        currentPolylines.add(mutableListOf())
        _pathPoints.value = currentPolylines
    }

    private fun addEmptyPolyline() = addDefaultPolylineSegment()

    private fun addPathPoint(location: Location?) {
        location?.let {
            val pos = LatLng(it.latitude, it.longitude)
            _currentLocation.value = pos

            val currentPolylines = _pathPoints.value.toMutableList()
            if (currentPolylines.isEmpty()) {
                currentPolylines.add(mutableListOf())
            }
            val lastPolyline = currentPolylines.last().toMutableList()
            lastPolyline.add(pos)
            currentPolylines[currentPolylines.lastIndex] = lastPolyline
            _pathPoints.value = currentPolylines
        }
    }

    private fun startForegroundService() {
        startTimer()

        val channel = NotificationChannel(
            NOTIFICATION_CHANNEL_ID,
            NOTIFICATION_CHANNEL_NAME,
            NotificationManager.IMPORTANCE_LOW
        )
        notificationManager.createNotificationChannel(channel)

        curNotificationBuilder = NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setAutoCancel(false)
            .setOngoing(true)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Running App")
            .setContentText("00:00:00")
            .setContentIntent(getMainActivityPendingIntent())

        val serviceType =
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION

        updateNotificationState(true)

        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            curNotificationBuilder.build(),
            serviceType
        )

        serviceScope.launch {
            _timeInMillis.collect { time ->
                if (!serviceKilled && ::curNotificationBuilder.isInitialized) {
                    val notification = curNotificationBuilder
                        .setContentText(getFormattedStopWatchTime(time))
                    notificationManager.notify(NOTIFICATION_ID, notification.build())
                }
            }
        }
    }

    private fun getMainActivityPendingIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            action = ACTION_SHOW_TRACKING_SCREEN
        }
        return PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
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

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        if (::locationHandlerThread.isInitialized) {
            locationHandlerThread.quitSafely()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private val _isTracking = MutableStateFlow(false)
        val isTracking: StateFlow<Boolean> = _isTracking.asStateFlow()

        private val _pathPoints = MutableStateFlow<Polylines>(mutableListOf())
        val pathPoints: StateFlow<Polylines> = _pathPoints.asStateFlow()

        private val _timeInMillis = MutableStateFlow(0L)
        val timeInMillis: StateFlow<Long> = _timeInMillis.asStateFlow()

        private val _currentLocation = MutableStateFlow<LatLng?>(null)
        val currentLocation: StateFlow<LatLng?> = _currentLocation.asStateFlow()
    }
}
