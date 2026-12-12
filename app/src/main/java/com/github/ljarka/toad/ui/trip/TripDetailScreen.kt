package com.github.ljarka.toad.ui.trip

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.github.ljarka.toad.data.trip.TripRouteUtils
import com.github.ljarka.toad.ui.map.ForestMapView
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.style.sources.GeoJsonSource

/**
 * Finished-trip detail (T-013): static route polyline, distance/duration/elevation stats,
 * "Zapisz wycieczkę" → Supabase `trips`. Photos on the route come with T-015.
 */
@Composable
fun TripDetailScreen(
    onBack: () -> Unit,
    viewModel: TripDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val selectedPhoto by viewModel.selectedPhoto.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var routeSource by remember { mutableStateOf<GeoJsonSource?>(null) }
    var planSource by remember { mutableStateOf<GeoJsonSource?>(null) }
    var photosSource by remember { mutableStateOf<GeoJsonSource?>(null) }
    var detailMap by remember { mutableStateOf<org.maplibre.android.maps.MapLibreMap?>(null) }
    var cameraFitDone by remember { mutableStateOf(false) }
    val currentPhotos by rememberUpdatedState(state.photos)

    LaunchedEffect(state.photos, photosSource) {
        val source = photosSource ?: return@LaunchedEffect
        updateTripPhotos(source, state.photos)
    }

    // Waypoints load async; fit the camera once both map and route are available.
    LaunchedEffect(state.waypoints, detailMap) {
        val map = detailMap ?: return@LaunchedEffect
        if (!cameraFitDone && state.waypoints.size >= 2) {
            val builder = LatLngBounds.Builder()
            state.waypoints.forEach { builder.include(LatLng(it.lat, it.lon)) }
            map.moveCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 64))
            cameraFitDone = true
        }
    }

    LaunchedEffect(detailMap) {
        val map = detailMap ?: return@LaunchedEffect
        map.addOnMapClickListener { latLng ->
            val features = map.queryRenderedFeatures(
                map.projection.toScreenLocation(latLng), TRIP_PHOTOS_LAYER_ID,
            )
            val id = features.firstOrNull()?.getStringProperty("id")
            val hit = currentPhotos.firstOrNull { it.id == id }
            if (hit != null) {
                viewModel.selectPhoto(hit)
                true
            } else {
                false
            }
        }
    }

    LaunchedEffect(state.errorMessage) {
        val msg = state.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.onErrorShown()
    }

    LaunchedEffect(state.planPoints, planSource) {
        val source = planSource ?: return@LaunchedEffect
        updatePlannedRoute(source, state.planPoints)
    }

    LaunchedEffect(state.waypoints, routeSource) {
        val source = routeSource ?: return@LaunchedEffect
        updateTripRoute(source, state.waypoints)
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                ForestMapView(modifier = Modifier.fillMaxSize()) { map, style ->
                    planSource = addPlannedRouteLayer(style).also { updatePlannedRoute(it, state.planPoints) }
                    val source = addTripRouteLayer(style)
                    routeSource = source
                    val photoSource = addTripPhotosLayer(style)
                    photosSource = photoSource
                    detailMap = map
                    updateTripRoute(source, state.waypoints)
                    updateTripPhotos(photoSource, state.photos)
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    StatColumn("Dystans", TripRouteUtils.formatDistance(state.distanceM))
                    StatColumn("Czas", TripRouteUtils.formatDuration(state.durationMillis))
                    StatColumn("Przewyższenie", "${state.elevationGainM.toInt()} m")
                }
                state.planCompliancePercent?.let { percent ->
                    PlanComplianceText(percent, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
                }
            }

            if (state.photos.isNotEmpty()) {
                TripPhotoStrip(
                    photos = state.photos,
                    onPhotoClick = viewModel::selectPhoto,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                )
            }

            if (state.waypoints.size < 2) {
                Text(
                    "Za mało punktów GPS, aby zapisać trasę.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Wróć")
                }
                Button(
                    onClick = viewModel::save,
                    enabled = !state.isSaving && !state.saved && state.waypoints.size >= 2,
                    modifier = Modifier.weight(1f),
                ) {
                    when {
                        state.isSaving -> CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        state.saved -> Text("Zapisano ✓")
                        else -> Text("Zapisz wycieczkę")
                    }
                }
            }
        }
    }

    selectedPhoto?.let { photo ->
        TripPhotoSheet(photo = photo, onDismiss = viewModel::clearPhoto)
    }
}

@Composable
private fun StatColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium)
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
