package com.github.ljarka.toad.ui.trip

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.github.ljarka.toad.data.trip.TripRouteUtils

/** 48 × 48 dp route thumbnail; renders a normalised polyline of the trip route (T-016). */
@Composable
internal fun TripRouteThumb(route: String?, modifier: Modifier = Modifier) {
    val points = route?.let { TripRouteUtils.parseLineStringEwkt(it) } ?: emptyList()
    val trackColor = Color(0xFF2E5E3A)

    Box(
        modifier = modifier
            .size(48.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (points.size >= 2) {
            Canvas(modifier = Modifier.size(44.dp)) {
                val minLat = points.minOf { it.first }
                val maxLat = points.maxOf { it.first }
                val minLon = points.minOf { it.second }
                val maxLon = points.maxOf { it.second }
                val latRange = (maxLat - minLat).takeIf { it > 0 } ?: 1.0
                val lonRange = (maxLon - minLon).takeIf { it > 0 } ?: 1.0

                val path = Path()
                points.forEachIndexed { i, (lat, lon) ->
                    val x = ((lon - minLon) / lonRange * size.width).toFloat()
                    val y = ((maxLat - lat) / latRange * size.height).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = trackColor,
                    style = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }
    }
}
