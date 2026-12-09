package com.github.ljarka.toad.ui.trip

import com.github.ljarka.toad.data.trip.TripWaypointEntity
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory.lineCap
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineJoin
import org.maplibre.android.style.layers.PropertyFactory.lineOpacity
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.Property

/** Live trip route polyline on MapLibre (T-013): 4dp, Primary green, opacity 0.85. */
internal const val TRIP_ROUTE_SOURCE_ID = "trip-route"
internal const val TRIP_ROUTE_LAYER_ID = "trip-route-line"

internal fun addTripRouteLayer(style: Style): GeoJsonSource {
    val source = GeoJsonSource(TRIP_ROUTE_SOURCE_ID)
    style.addSource(source)
    style.addLayer(
        LineLayer(TRIP_ROUTE_LAYER_ID, TRIP_ROUTE_SOURCE_ID).apply {
            setProperties(
                lineWidth(4f),
                lineColor("#2E5E3A"),
                lineOpacity(0.85f),
                lineCap(Property.LINE_CAP_ROUND),
                lineJoin(Property.LINE_JOIN_ROUND),
            )
        },
    )
    return source
}

internal fun updateTripRoute(source: GeoJsonSource, waypoints: List<TripWaypointEntity>) {
    if (waypoints.size < 2) {
        // LineString needs >= 2 points; clear the source with an empty collection instead.
        source.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
        return
    }
    val coords = waypoints.map { Point.fromLngLat(it.lon, it.lat) }
    source.setGeoJson(LineString.fromLngLats(coords))
}

/** Renders a route from a list of (lat, lon) pairs (T-016 history detail). */
internal fun updateTripRouteFromPoints(source: GeoJsonSource, points: List<Pair<Double, Double>>) {
    if (points.size < 2) {
        source.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
        return
    }
    val coords = points.map { (lat, lon) -> Point.fromLngLat(lon, lat) }
    source.setGeoJson(LineString.fromLngLats(coords))
}
