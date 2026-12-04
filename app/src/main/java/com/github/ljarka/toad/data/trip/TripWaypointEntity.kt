package com.github.ljarka.toad.data.trip

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** One GPS fix recorded during an active trip (T-013). */
@Entity(
    tableName = "trip_waypoints",
    indices = [Index("trip_id")],
)
data class TripWaypointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "trip_id") val tripId: String,
    val lat: Double,
    val lon: Double,
    val alt: Double?,
    /** Epoch milliseconds of the fix. */
    val ts: Long,
)
