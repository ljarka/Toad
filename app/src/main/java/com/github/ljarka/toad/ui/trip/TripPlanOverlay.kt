package com.github.ljarka.toad.ui.trip

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.github.ljarka.toad.data.trip.TripRouteUtils
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.lineCap
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineDasharray
import org.maplibre.android.style.layers.PropertyFactory.lineJoin
import org.maplibre.android.style.layers.PropertyFactory.lineOpacity
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.layers.PropertyFactory.textAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.textColor
import org.maplibre.android.style.layers.PropertyFactory.textField
import org.maplibre.android.style.layers.PropertyFactory.textFont
import org.maplibre.android.style.layers.PropertyFactory.textIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.textSize
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

/**
 * Planned route overlay (T-017): dashed blue line, plus numbered waypoint circles in the editor.
 * Add the plan layer before [addTripRouteLayer] so the recorded track draws on top of it.
 */
internal const val TRIP_PLAN_SOURCE_ID = "trip-plan"
internal const val TRIP_PLAN_LAYER_ID = "trip-plan-line"
internal const val TRIP_PLAN_POINTS_SOURCE_ID = "trip-plan-points"
internal const val TRIP_PLAN_POINTS_LAYER_ID = "trip-plan-point"
internal const val TRIP_PLAN_LABELS_LAYER_ID = "trip-plan-point-label"
internal const val TRIP_PLAN_COLOR = "#4A90D9"

internal fun addPlannedRouteLayer(style: Style): GeoJsonSource {
    val source = GeoJsonSource(TRIP_PLAN_SOURCE_ID)
    style.addSource(source)
    style.addLayer(
        LineLayer(TRIP_PLAN_LAYER_ID, TRIP_PLAN_SOURCE_ID).apply {
            setProperties(
                lineWidth(4f),
                lineColor(TRIP_PLAN_COLOR),
                lineOpacity(0.9f),
                lineDasharray(arrayOf(2f, 1.5f)),
                lineCap(Property.LINE_CAP_BUTT),
                lineJoin(Property.LINE_JOIN_ROUND),
            )
        },
    )
    return source
}

/** Draws the plan polyline from (lat, lon) points; clears it when fewer than 2 points. */
internal fun updatePlannedRoute(source: GeoJsonSource, points: List<Pair<Double, Double>>) {
    if (points.size < 2) {
        source.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
        return
    }
    source.setGeoJson(LineString.fromLngLats(points.map { (lat, lon) -> Point.fromLngLat(lon, lat) }))
}

/** Editor-only numbered waypoint circles; features carry `index` for drag hit-testing. */
internal fun addPlanWaypointLayers(style: Style): GeoJsonSource {
    val source = GeoJsonSource(TRIP_PLAN_POINTS_SOURCE_ID)
    style.addSource(source)
    style.addLayer(
        CircleLayer(TRIP_PLAN_POINTS_LAYER_ID, TRIP_PLAN_POINTS_SOURCE_ID).apply {
            setProperties(
                circleRadius(12f),
                circleColor(TRIP_PLAN_COLOR),
                circleStrokeColor("#FFFFFF"),
                circleStrokeWidth(2f),
            )
        },
    )
    style.addLayer(
        SymbolLayer(TRIP_PLAN_LABELS_LAYER_ID, TRIP_PLAN_POINTS_SOURCE_ID).apply {
            setProperties(
                textField(Expression.get("label")),
                textFont(arrayOf("Noto Sans Regular")),
                textSize(12f),
                textColor("#FFFFFF"),
                textAllowOverlap(true),
                textIgnorePlacement(true),
            )
        },
    )
    return source
}

internal fun updatePlanWaypoints(source: GeoJsonSource, points: List<Pair<Double, Double>>) {
    val features = points.mapIndexed { i, (lat, lon) ->
        Feature.fromGeometry(Point.fromLngLat(lon, lat)).apply {
            addNumberProperty("index", i)
            addStringProperty("label", "${i + 1}")
        }
    }
    source.setGeoJson(FeatureCollection.fromFeatures(features))
}

/** "Zgodność z planem X%" line under the trip stats (T-017), in the plan line colour. */
@Composable
internal fun PlanComplianceText(percent: Int, modifier: Modifier = Modifier) {
    Text(
        "┅ Zgodność z planem: $percent% (≤ ${TripRouteUtils.PLAN_TOLERANCE_M.toInt()} m od planu)",
        style = MaterialTheme.typography.bodyMedium,
        color = Color(0xFF4A90D9),
        modifier = modifier,
    )
}
