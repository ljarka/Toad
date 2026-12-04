package com.github.ljarka.toad.ui.trip

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.github.ljarka.toad.data.trip.TripWaypointEntity
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineOpacity
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

private const val SOURCE_TRIP_ROUTE = "trip-route"
private const val LAYER_TRIP_ROUTE = "trip-route-line"

@Composable
fun TripMapOverlay(
    style: Style?,
    waypoints: List<TripWaypointEntity>,
) {
    LaunchedEffect(style) {
        style ?: return@LaunchedEffect
        if (style.getSourceAs<GeoJsonSource>(SOURCE_TRIP_ROUTE) == null) {
            style.addSource(GeoJsonSource(SOURCE_TRIP_ROUTE))
            style.addLayer(
                LineLayer(LAYER_TRIP_ROUTE, SOURCE_TRIP_ROUTE).apply {
                    setProperties(
                        lineColor("#2E5E3A"),
                        lineWidth(4f),
                        lineOpacity(0.85f),
                    )
                },
            )
        }
    }

    LaunchedEffect(waypoints, style) {
        style ?: return@LaunchedEffect
        val coords = waypoints.map { Point.fromLngLat(it.lon, it.lat) }
        if (coords.size >= 2) {
            style.getSourceAs<GeoJsonSource>(SOURCE_TRIP_ROUTE)
                ?.setGeoJson(LineString.fromLngLats(coords))
        }
    }
}
