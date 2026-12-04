package com.github.ljarka.toad

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.github.ljarka.toad.data.species.SpeciesSeeder
import com.github.ljarka.toad.service.TripRecordingService
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import javax.inject.Inject

@HiltAndroidApp
class ToadApp : Application() {

    @Inject lateinit var speciesSeeder: SpeciesSeeder

    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(this)
        createNotificationChannels()
        CoroutineScope(Dispatchers.IO).launch {
            speciesSeeder.seedIfEmpty()
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                TripRecordingService.CHANNEL_ID,
                "Nagrywanie trasy",
                NotificationManager.IMPORTANCE_LOW,
            ).apply { description = "Powiadomienie aktywnej wycieczki" }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}
