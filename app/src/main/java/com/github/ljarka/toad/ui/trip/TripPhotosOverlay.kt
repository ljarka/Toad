package com.github.ljarka.toad.ui.trip

import com.github.ljarka.toad.data.supabase.MapPhotoDto
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleOpacity
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

/** Trip photo pins (T-015): cap-brown dots with white stroke, tap target for the photo sheet. */
internal const val TRIP_PHOTOS_SOURCE_ID = "trip-photos"
internal const val TRIP_PHOTOS_LAYER_ID = "trip-photo-pins"

internal fun addTripPhotosLayer(style: Style): GeoJsonSource {
    val source = GeoJsonSource(TRIP_PHOTOS_SOURCE_ID)
    style.addSource(source)
    style.addLayer(
        CircleLayer(TRIP_PHOTOS_LAYER_ID, TRIP_PHOTOS_SOURCE_ID).apply {
            setProperties(
                circleColor("#8B5A2B"),
                circleRadius(9f),
                circleOpacity(0.95f),
                circleStrokeColor("#ffffff"),
                circleStrokeWidth(2f),
            )
        },
    )
    return source
}

internal fun updateTripPhotos(source: GeoJsonSource, photos: List<MapPhotoDto>) {
    val features = photos.map { photo ->
        Feature.fromGeometry(Point.fromLngLat(photo.lon, photo.lat)).apply {
            addStringProperty("id", photo.id)
        }
    }
    source.setGeoJson(FeatureCollection.fromFeatures(features))
}
