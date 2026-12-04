package com.github.ljarka.toad.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.github.ljarka.toad.MainActivity
import com.github.ljarka.toad.R
import com.github.ljarka.toad.data.trip.TripRecordingManager
import com.github.ljarka.toad.data.trip.TripRouteUtils
import com.github.ljarka.toad.data.trip.TripStatus
import com.github.ljarka.toad.data.trip.TripWaypointDao
import com.github.ljarka.toad.data.trip.TripWaypointEntity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground service recording the GPS track of an active trip (T-013, architecture rule 6:
 * location only while a trip is active, never in the background otherwise).
 * Uses [LocationManager] — no Play Services dependency (consistent with T-009).
 */
@AndroidEntryPoint
class TripRecordingService : Service() {

    @Inject lateinit var tripRecordingManager: TripRecordingManager

    @Inject lateinit var tripWaypointDao: TripWaypointDao

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var lastFix: Location? = null
    private var tickerRunning = false

    private val locationListener = LocationListener { location -> onLocation(location) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startRecording(intent.getStringExtra(EXTRA_TRIP_ID))
            ACTION_PAUSE -> pauseRecording()
            ACTION_RESUME -> resumeRecording()
            ACTION_STOP -> stopRecording()
        }
        return START_NOT_STICKY
    }

    private fun startRecording(tripId: String?) {
        if (tripId.isNullOrBlank()) {
            stopSelf()
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            stopSelf()
            return
        }
        createNotificationChannel()
        tripRecordingManager.update {
            it.copy(
                status = TripStatus.RECORDING,
                tripId = tripId,
                startedAt = System.currentTimeMillis(),
                pausedMillis = 0L,
                pauseStartedAt = 0L,
                endedAt = 0L,
                distanceM = 0.0,
            )
        }
        lastFix = null
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
        )
        requestLocationUpdates()
        startNotificationTicker()
    }

    private fun pauseRecording() {
        if (tripRecordingManager.session.value.status != TripStatus.RECORDING) return
        removeLocationUpdates()
        tripRecordingManager.update {
            it.copy(status = TripStatus.PAUSED, pauseStartedAt = System.currentTimeMillis())
        }
        updateNotification()
    }

    private fun resumeRecording() {
        if (tripRecordingManager.session.value.status != TripStatus.PAUSED) return
        val now = System.currentTimeMillis()
        tripRecordingManager.update {
            it.copy(
                status = TripStatus.RECORDING,
                pausedMillis = it.pausedMillis + (now - it.pauseStartedAt),
                pauseStartedAt = 0L,
            )
        }
        lastFix = null
        requestLocationUpdates()
        updateNotification()
    }

    private fun stopRecording() {
        removeLocationUpdates()
        val now = System.currentTimeMillis()
        tripRecordingManager.update {
            val paused = if (it.status == TripStatus.PAUSED) now - it.pauseStartedAt else 0L
            it.copy(
                status = TripStatus.ENDED,
                endedAt = now,
                pausedMillis = it.pausedMillis + paused,
                pauseStartedAt = 0L,
            )
        }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    @Suppress("MissingPermission")
    private fun requestLocationUpdates() {
        val lm = getSystemService(LOCATION_SERVICE) as LocationManager
        runCatching {
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 5_000L, 5f, locationListener)
        }
    }

    private fun removeLocationUpdates() {
        val lm = getSystemService(LOCATION_SERVICE) as LocationManager
        runCatching { lm.removeUpdates(locationListener) }
    }

    private fun onLocation(location: Location) {
        val session = tripRecordingManager.session.value
        val tripId = session.tripId ?: return
        if (session.status != TripStatus.RECORDING) return
        val previous = lastFix
        lastFix = location
        scope.launch {
            runCatching {
                tripWaypointDao.insert(
                    TripWaypointEntity(
                        tripId = tripId,
                        lat = location.latitude,
                        lon = location.longitude,
                        alt = if (location.hasAltitude()) location.altitude else null,
                        ts = location.time.takeIf { it > 0 } ?: System.currentTimeMillis(),
                    ),
                )
            }
        }
        if (previous != null) {
            val segment = TripRouteUtils.distanceM(
                previous.latitude, previous.longitude,
                location.latitude, location.longitude,
            )
            tripRecordingManager.update { it.copy(distanceM = it.distanceM + segment) }
        }
    }

    private fun startNotificationTicker() {
        if (tickerRunning) return
        tickerRunning = true
        scope.launch {
            while (isActive) {
                delay(30_000L)
                if (tripRecordingManager.session.value.status == TripStatus.IDLE ||
                    tripRecordingManager.session.value.status == TripStatus.ENDED
                ) {
                    break
                }
                updateNotification()
            }
            tickerRunning = false
        }
    }

    private fun updateNotification() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val session = tripRecordingManager.session.value
        val elapsed = session.elapsedMillis(System.currentTimeMillis())
        val text = when (session.status) {
            TripStatus.PAUSED -> "Wstrzymano · ${TripRouteUtils.formatDistance(session.distanceM)} · ${TripRouteUtils.formatDuration(elapsed)}"
            else -> "${TripRouteUtils.formatDistance(session.distanceM)} · ${TripRouteUtils.formatDuration(elapsed)}"
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_mushroom)
            .setContentTitle("Nagrywanie trasy")
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Nagrywanie wycieczki",
            NotificationManager.IMPORTANCE_LOW,
        )
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        removeLocationUpdates()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.github.ljarka.toad.trip.START"
        const val ACTION_PAUSE = "com.github.ljarka.toad.trip.PAUSE"
        const val ACTION_RESUME = "com.github.ljarka.toad.trip.RESUME"
        const val ACTION_STOP = "com.github.ljarka.toad.trip.STOP"
        const val EXTRA_TRIP_ID = "trip_id"

        private const val CHANNEL_ID = "trip_recording"
        private const val NOTIFICATION_ID = 1001
    }
}
