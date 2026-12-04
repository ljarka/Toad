package com.github.ljarka.toad.service

import android.app.Notification
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.github.ljarka.toad.data.trip.TripSessionManager
import com.github.ljarka.toad.data.trip.TripWaypointDao
import com.github.ljarka.toad.data.trip.TripWaypointEntity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

@AndroidEntryPoint
class TripRecordingService : Service(), LocationListener {

    companion object {
        const val ACTION_START = "ACTION_START"
        const val ACTION_PAUSE = "ACTION_PAUSE"
        const val ACTION_RESUME = "ACTION_RESUME"
        const val ACTION_STOP = "ACTION_STOP"
        const val EXTRA_TRIP_ID = "EXTRA_TRIP_ID"
        const val NOTIFICATION_ID = 1001
        const val CHANNEL_ID = "trip_recording"
    }

    @Inject lateinit var dao: TripWaypointDao
    @Inject lateinit var session: TripSessionManager

    private lateinit var locationManager: LocationManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val handler = Handler(Looper.getMainLooper())
    private var distanceM = 0.0
    private var lastLocation: Location? = null

    private val notificationUpdater = object : Runnable {
        override fun run() {
            updateNotification()
            handler.postDelayed(this, 30_000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val tripId = intent.getStringExtra(EXTRA_TRIP_ID) ?: return START_NOT_STICKY
                session.startTrip(tripId)
                distanceM = 0.0
                lastLocation = null
                startForeground(NOTIFICATION_ID, buildNotification())
                requestLocationUpdates()
                handler.post(notificationUpdater)
            }
            ACTION_PAUSE -> {
                session.pause()
                removeLocationUpdates()
                handler.removeCallbacks(notificationUpdater)
                updateNotification()
            }
            ACTION_RESUME -> {
                session.resume()
                requestLocationUpdates()
                handler.post(notificationUpdater)
            }
            ACTION_STOP -> {
                session.end()
                removeLocationUpdates()
                handler.removeCallbacks(notificationUpdater)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    override fun onLocationChanged(location: Location) {
        val tripId = session.currentTripId.value ?: return
        lastLocation?.let { prev ->
            distanceM += haversineM(prev.latitude, prev.longitude, location.latitude, location.longitude)
        }
        lastLocation = location
        scope.launch {
            dao.insert(
                TripWaypointEntity(
                    tripId = tripId,
                    lat = location.latitude,
                    lon = location.longitude,
                    alt = if (location.hasAltitude()) location.altitude else null,
                    ts = location.time,
                )
            )
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        removeLocationUpdates()
        handler.removeCallbacks(notificationUpdater)
        scope.cancel()
        super.onDestroy()
    }

    @Suppress("MissingPermission")
    private fun requestLocationUpdates() {
        try {
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                5_000L,
                5f,
                this,
                Looper.getMainLooper(),
            )
        } catch (_: Exception) {}
    }

    private fun removeLocationUpdates() {
        try { locationManager.removeUpdates(this) } catch (_: Exception) {}
    }

    private fun buildNotification(): Notification {
        val km = "%.2f km".format(distanceM / 1000.0)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("Nagrywanie trasy")
            .setContentText("$km · ${formatElapsed()}")
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    private fun updateNotification() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun formatElapsed(): String {
        val startMs = session.startTimeMs.value
        val elapsedMs = if (startMs > 0) System.currentTimeMillis() - startMs else 0L
        val h = TimeUnit.MILLISECONDS.toHours(elapsedMs)
        val m = TimeUnit.MILLISECONDS.toMinutes(elapsedMs) % 60
        val s = TimeUnit.MILLISECONDS.toSeconds(elapsedMs) % 60
        return "%02d:%02d:%02d".format(h, m, s)
    }

    private fun haversineM(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * r * asin(sqrt(a))
    }
}
