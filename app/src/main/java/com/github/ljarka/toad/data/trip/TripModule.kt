package com.github.ljarka.toad.data.trip

import com.github.ljarka.toad.data.species.AppDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object TripModule {
    @Provides
    fun provideTripWaypointDao(db: AppDatabase): TripWaypointDao = db.tripWaypointDao()
}
