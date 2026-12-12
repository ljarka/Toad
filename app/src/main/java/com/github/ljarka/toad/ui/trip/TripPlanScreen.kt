package com.github.ljarka.toad.ui.trip

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.PointF
import android.graphics.RectF
import android.view.MotionEvent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.github.ljarka.toad.data.trip.TripRouteUtils
import com.github.ljarka.toad.ui.map.ForestMapView
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.sources.GeoJsonSource

/**
 * Plan editor (T-017, route `tripPlan`, login-gated): tap the map to append a numbered waypoint,
 * drag a waypoint to move it, undo/clear, save with an optional title.
 */
@Composable
fun TripPlanScreen(
    onBack: () -> Unit,
    viewModel: TripPlanViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    val userPosition by viewModel.userPosition.collectAsState()
    var cameraCentered by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var lineSource by remember { mutableStateOf<GeoJsonSource?>(null) }
    var pointsSource by remember { mutableStateOf<GeoJsonSource?>(null) }
    var dragIndex by remember { mutableStateOf<Int?>(null) }
    var showSaveDialog by remember { mutableStateOf(false) }
    val hitSlopPx = with(LocalDensity.current) { 20.dp.toPx() }

    LaunchedEffect(state.saved) {
        if (state.saved) onBack()
    }

    LaunchedEffect(state.errorMessage) {
        val msg = state.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.onErrorShown()
    }

    // Fly to the user once their position is known, unless they already started drawing elsewhere.
    LaunchedEffect(userPosition, map) {
        val m = map ?: return@LaunchedEffect
        val (lat, lon) = userPosition ?: return@LaunchedEffect
        if (!cameraCentered && state.points.isEmpty()) {
            m.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(lat, lon), 14.0))
        }
        cameraCentered = true
    }

    LaunchedEffect(state.points, lineSource, pointsSource) {
        lineSource?.let { updatePlannedRoute(it, state.points) }
        pointsSource?.let { updatePlanWaypoints(it, state.points) }
    }

    // Drag: a touch that starts on a waypoint is consumed (no map pan) and moves that waypoint.
    val onTouch: (MotionEvent) -> Boolean = touch@{ event ->
        val m = map ?: return@touch false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val box = RectF(event.x - hitSlopPx, event.y - hitSlopPx, event.x + hitSlopPx, event.y + hitSlopPx)
                val hit = m.queryRenderedFeatures(box, TRIP_PLAN_POINTS_LAYER_ID)
                    .maxByOrNull { it.getNumberProperty("index")?.toInt() ?: -1 }
                dragIndex = hit?.getNumberProperty("index")?.toInt()
                dragIndex != null
            }
            MotionEvent.ACTION_MOVE -> {
                val index = dragIndex ?: return@touch false
                val latLng = m.projection.fromScreenLocation(PointF(event.x, event.y))
                viewModel.movePoint(index, latLng.latitude, latLng.longitude)
                true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val wasDragging = dragIndex != null
                dragIndex = null
                wasDragging
            }
            else -> dragIndex != null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ForestMapView(modifier = Modifier.fillMaxSize(), onTouch = onTouch) { m, style ->
            lineSource = addPlannedRouteLayer(style).also { updatePlannedRoute(it, state.points) }
            pointsSource = addPlanWaypointLayers(style).also { updatePlanWaypoints(it, state.points) }
            map = m
            showUserDot(context, m, style)
            m.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(52.0, 19.4), 5.5))
            m.addOnMapClickListener { latLng ->
                viewModel.addPoint(latLng.latitude, latLng.longitude)
                true
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Card {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wstecz")
                }
            }
            Card(modifier = Modifier.padding(start = 8.dp).weight(1f)) {
                Text(
                    if (state.points.isEmpty()) {
                        "Dotknij mapy, aby dodać pierwszy punkt trasy."
                    } else {
                        "Dotknij, aby dodać punkt. Przeciągnij punkt, aby go przesunąć."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
        }

        Card(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(16.dp),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Plan: ${state.points.size} pkt · ${TripRouteUtils.formatDistance(state.lengthM)}",
                    style = MaterialTheme.typography.titleMedium,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = viewModel::undo,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        enabled = state.points.isNotEmpty() && !state.isSaving,
                        modifier = Modifier.weight(1f),
                    ) { Text("Cofnij") }
                    OutlinedButton(
                        onClick = viewModel::clear,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        enabled = state.points.isNotEmpty() && !state.isSaving,
                        modifier = Modifier.weight(1f),
                    ) { Text("Wyczyść") }
                    Button(
                        onClick = { showSaveDialog = true },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        enabled = state.canSave,
                        modifier = Modifier.weight(1.3f),
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(modifier = Modifier.padding(2.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Zapisz plan")
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.Center).padding(16.dp),
        )
    }

    if (showSaveDialog) {
        var title by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Zapisz plan") },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text("Nazwa (opcjonalnie)") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(onClick = {
                    showSaveDialog = false
                    viewModel.save(title)
                }) { Text("Zapisz") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Anuluj") }
            },
        )
    }
}

/** Shows the user position dot when location permission is granted (camera is not tied to it). */
@Suppress("MissingPermission")
private fun showUserDot(context: Context, map: MapLibreMap, style: Style) {
    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    if (!granted) return
    runCatching {
        val lc = map.locationComponent
        lc.activateLocationComponent(LocationComponentActivationOptions.builder(context, style).build())
        lc.isLocationComponentEnabled = true
        lc.cameraMode = CameraMode.NONE
        lc.renderMode = RenderMode.NORMAL
    }
}
