package com.github.ljarka.toad.data.trip

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trip_waypoints")
data class TripWaypointEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "trip_id") val tripId: String,
    val lat: Double,
    val lon: Double,
    val alt: Double?,
    val ts: Long,
)
