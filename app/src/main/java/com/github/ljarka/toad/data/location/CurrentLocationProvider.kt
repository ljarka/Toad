package com.github.ljarka.toad.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.Executors
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/** Outcome of a one-shot "where am I right now" request. */
sealed interface CurrentLocationResult {
    data class Fix(val lat: Double, val lon: Double) : CurrentLocationResult
    data object NoPermission : CurrentLocationResult
    data object NoFix : CurrentLocationResult
}

/**
 * One-shot *fresh* device position (T-014 car FAB). Never returns a stale cached fix:
 * a last-known location is used only when younger than [MAX_FIX_AGE_MS]; otherwise a
 * current fix is requested (GPS, then network), each with a timeout. Foreground-only,
 * no subscriptions are left running (AGENTS.md rule 6).
 */
@Singleton
class CurrentLocationProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val locationManager: LocationManager
        get() = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    fun hasPermission(): Boolean =
        LOCATION_PERMISSIONS.any {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }

    @SuppressLint("MissingPermission") // guarded by hasPermission()
    suspend fun currentLocation(): CurrentLocationResult {
        if (!hasPermission()) return CurrentLocationResult.NoPermission
        val lm = locationManager

        val cached = PROVIDERS.mapNotNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }
        freshest(cached.map { it to it.elapsedRealtimeNanos }, SystemClock.elapsedRealtimeNanos(), MAX_FIX_AGE_MS)
            ?.let { return it.toFix() }

        for ((provider, timeoutMs) in listOf(
            LocationManager.GPS_PROVIDER to GPS_TIMEOUT_MS,
            LocationManager.NETWORK_PROVIDER to NETWORK_TIMEOUT_MS,
        )) {
            val enabled = runCatching { lm.isProviderEnabled(provider) }.getOrDefault(false)
            if (!enabled) continue
            requestSingleFix(lm, provider, timeoutMs)?.let { return it.toFix() }
        }
        return CurrentLocationResult.NoFix
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleFix(lm: LocationManager, provider: String, timeoutMs: Long): Location? =
        withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine { cont ->
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                val started = runCatching {
                    LocationManagerCompat.getCurrentLocation(lm, provider, signal, executor) { location ->
                        if (cont.isActive) cont.resume(location)
                    }
                }
                // SecurityException (e.g. coarse-only grant asking GPS) or missing provider.
                if (started.isFailure && cont.isActive) cont.resume(null)
            }
        }

    private fun Location.toFix() = CurrentLocationResult.Fix(latitude, longitude)

    companion object {
        /** A cached fix older than this is not "here" anymore (user may have walked/driven away). */
        const val MAX_FIX_AGE_MS = 2 * 60 * 1000L
        private const val GPS_TIMEOUT_MS = 15_000L
        private const val NETWORK_TIMEOUT_MS = 5_000L
        private val PROVIDERS = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        val LOCATION_PERMISSIONS = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        )
        private val executor = Executors.newSingleThreadExecutor()
    }
}

/**
 * Newest candidate whose fix time (elapsed-realtime nanos) is at most [maxAgeMs] before [nowNanos];
 * null when none qualifies. Pure, so the freshness rule is unit-tested without Android.
 */
internal fun <T> freshest(candidates: List<Pair<T, Long>>, nowNanos: Long, maxAgeMs: Long): T? {
    val maxAgeNanos = maxAgeMs * 1_000_000
    return candidates
        .filter { (_, fixNanos) -> fixNanos in (nowNanos - maxAgeNanos)..nowNanos }
        .maxByOrNull { (_, fixNanos) -> fixNanos }
        ?.first
}
