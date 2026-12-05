package com.github.ljarka.toad.data.car

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Where the user left the car (T-014). Local-only, per-device; survives app restarts. */
data class CarLocation(
    val lat: Double,
    val lon: Double,
    /** Epoch ms when the pin was saved. */
    val savedAt: Long,
)

private val Context.carDataStore: DataStore<Preferences> by preferencesDataStore(name = "car_prefs")

@Singleton
class CarLocationRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val latKey = doublePreferencesKey("car_lat")
    private val lonKey = doublePreferencesKey("car_lon")
    private val savedAtKey = longPreferencesKey("car_saved_at")

    val carLocation: Flow<CarLocation?> = context.carDataStore.data.map { prefs ->
        val lat = prefs[latKey] ?: return@map null
        val lon = prefs[lonKey] ?: return@map null
        CarLocation(lat, lon, prefs[savedAtKey] ?: 0L)
    }

    suspend fun save(lat: Double, lon: Double) {
        context.carDataStore.edit { prefs ->
            prefs[latKey] = lat
            prefs[lonKey] = lon
            prefs[savedAtKey] = System.currentTimeMillis()
        }
    }

    suspend fun clear() {
        context.carDataStore.edit { prefs ->
            prefs.remove(latKey)
            prefs.remove(lonKey)
            prefs.remove(savedAtKey)
        }
    }
}
