package com.github.ljarka.toad.data.trip

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TripWaypointDao {
    @Insert
    suspend fun insert(waypoint: TripWaypointEntity)

    @Query("SELECT * FROM trip_waypoints WHERE trip_id = :tripId ORDER BY ts")
    fun observeWaypoints(tripId: String): Flow<List<TripWaypointEntity>>

    @Query("SELECT * FROM trip_waypoints WHERE trip_id = :tripId ORDER BY ts")
    suspend fun getWaypoints(tripId: String): List<TripWaypointEntity>

    @Query("DELETE FROM trip_waypoints WHERE trip_id = :tripId")
    suspend fun deleteForTrip(tripId: String)
}
