package com.github.ljarka.toad.data.species

import androidx.room.Database
import androidx.room.RoomDatabase
import com.github.ljarka.toad.data.trip.TripWaypointDao
import com.github.ljarka.toad.data.trip.TripWaypointEntity
import com.github.ljarka.toad.data.weather.WeatherCacheDao
import com.github.ljarka.toad.data.weather.WeatherCacheEntity

@Database(
    entities = [SpeciesEntity::class, SpeciesFts::class, WeatherCacheEntity::class, TripWaypointEntity::class],
    version = 4,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun speciesDao(): SpeciesDao
    abstract fun weatherCacheDao(): WeatherCacheDao
    abstract fun tripWaypointDao(): TripWaypointDao
}
