package com.github.ljarka.toad.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.core.content.ContextCompat
import com.github.ljarka.toad.R
import com.github.ljarka.toad.data.car.CarLocation
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.iconImage
import org.maplibre.android.style.layers.PropertyFactory.iconSize
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

/** Car pin overlay (T-014): distinctive car icon, 1.5x size, tap target for the info sheet. */
internal const val CAR_SOURCE_ID = "car-source"
internal const val CAR_LAYER_ID = "car-pin"
private const val CAR_ICON_ID = "car-icon"

internal fun addCarLayer(style: Style, context: Context): GeoJsonSource {
    if (style.getImage(CAR_ICON_ID) == null) {
        ContextCompat.getDrawable(context, R.drawable.ic_car_marker)?.let { drawable ->
            val bitmap = Bitmap.createBitmap(
                drawable.intrinsicWidth.coerceAtLeast(1),
                drawable.intrinsicHeight.coerceAtLeast(1),
                Bitmap.Config.ARGB_8888,
            )
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            style.addImage(CAR_ICON_ID, bitmap)
        }
    }
    val source = GeoJsonSource(CAR_SOURCE_ID)
    style.addSource(source)
    style.addLayer(
        SymbolLayer(CAR_LAYER_ID, CAR_SOURCE_ID).apply {
            setProperties(
                iconImage(CAR_ICON_ID),
                iconSize(1.5f),
                iconAllowOverlap(true),
            )
        },
    )
    return source
}

internal fun updateCarSource(source: GeoJsonSource, location: CarLocation?) {
    if (location == null) {
        source.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
    } else {
        source.setGeoJson(Feature.fromGeometry(Point.fromLngLat(location.lon, location.lat)))
    }
}
