package com.github.ljarka.toad

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import com.github.ljarka.toad.data.species.SpeciesSeeder
import com.github.ljarka.toad.service.TripRecordingService
import dagger.hilt.android.HiltAndroidApp
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.coil.coil3
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import javax.inject.Inject

@HiltAndroidApp
class ToadApp : Application(), SingletonImageLoader.Factory {

    @Inject lateinit var speciesSeeder: SpeciesSeeder
    @Inject lateinit var supabase: SupabaseClient

    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(this)
        createNotificationChannels()
        CoroutineScope(Dispatchers.IO).launch {
            speciesSeeder.seedIfEmpty()
        }
    }

    /** Lets Coil load photos from the private Storage bucket (ADR-0009). */
    @OptIn(SupabaseExperimental::class)
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(supabase.coil3) }
            .build()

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
