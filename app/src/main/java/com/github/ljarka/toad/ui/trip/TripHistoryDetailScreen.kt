package com.github.ljarka.toad.ui.trip

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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

/** Trip history detail (T-016): saved route, photos, share toggle, delete. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripHistoryDetailScreen(
    onBack: () -> Unit,
    viewModel: TripHistoryDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val selectedPhoto by viewModel.selectedPhoto.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var routeSource by remember { mutableStateOf<GeoJsonSource?>(null) }
    var planSource by remember { mutableStateOf<GeoJsonSource?>(null) }
    var photosSource by remember { mutableStateOf<GeoJsonSource?>(null) }
    var cameraFitDone by remember { mutableStateOf(false) }

    LaunchedEffect(state.deleted) {
        if (state.deleted) onBack()
    }

    LaunchedEffect(state.errorMessage) {
        val msg = state.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.onErrorShown()
    }

    LaunchedEffect(state.routePoints, routeSource) {
        val source = routeSource ?: return@LaunchedEffect
        updateTripRouteFromPoints(source, state.routePoints)
    }

    LaunchedEffect(state.planPoints, planSource) {
        val source = planSource ?: return@LaunchedEffect
        updatePlannedRoute(source, state.planPoints)
    }

    LaunchedEffect(state.photos, photosSource) {
        val source = photosSource ?: return@LaunchedEffect
        updateTripPhotos(source, state.photos)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.title ?: "Wycieczka") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wstecz")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
            return@Scaffold
        }

        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                ForestMapView(modifier = Modifier.fillMaxSize()) { map, style ->
                    planSource = addPlannedRouteLayer(style).also { updatePlannedRoute(it, state.planPoints) }
                    val rSource = addTripRouteLayer(style)
                    routeSource = rSource
                    updateTripRouteFromPoints(rSource, state.routePoints)

                    val pSource = addTripPhotosLayer(style)
                    photosSource = pSource
                    updateTripPhotos(pSource, state.photos)

                    if (!cameraFitDone && state.routePoints.size >= 2) {
                        val builder = LatLngBounds.Builder()
                        state.routePoints.forEach { (lat, lon) -> builder.include(LatLng(lat, lon)) }
                        map.moveCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 64))
                        cameraFitDone = true
                    }

                    map.addOnMapClickListener { latLng ->
                        val features = map.queryRenderedFeatures(
                            map.projection.toScreenLocation(latLng), TRIP_PHOTOS_LAYER_ID,
                        )
                        val id = features.firstOrNull()?.getStringProperty("id")
                        val hit = state.photos.firstOrNull { it.id == id }
                        if (hit != null) { viewModel.selectPhoto(hit); true } else false
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    StatCol("Dystans", state.distanceM?.let { TripRouteUtils.formatDistance(it) } ?: "—")
                    StatCol("Czas", state.durationMillis?.let { TripRouteUtils.formatDuration(it) } ?: "—")
                    StatCol("Zdjęcia", "${state.photos.size}")
                }
                state.planCompliancePercent?.let { percent ->
                    PlanComplianceText(percent, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
                }
            }

            if (state.photos.isNotEmpty()) {
                TripPhotoStrip(
                    photos = state.photos,
                    onPhotoClick = viewModel::selectPhoto,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Publiczna wycieczka", style = MaterialTheme.typography.bodyMedium)
                if (state.isUpdating) {
                    CircularProgressIndicator(modifier = Modifier.padding(end = 12.dp))
                } else {
                    Switch(
                        checked = state.isPublic,
                        onCheckedChange = viewModel::setPublic,
                    )
                }
            }

            OutlinedButton(
                onClick = viewModel::promptDelete,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
                enabled = !state.isUpdating,
            ) {
                Text("Usuń wycieczkę")
            }
        }
    }

    if (state.showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = viewModel::cancelDelete,
            title = { Text("Usuń wycieczkę?") },
            text = { Text("Tej operacji nie można cofnąć.") },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmDelete,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                    ),
                ) { Text("Usuń") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDelete) { Text("Anuluj") }
            },
        )
    }

    selectedPhoto?.let { photo ->
        TripPhotoSheet(photo = photo, onDismiss = viewModel::clearPhoto)
    }
}

@Composable
private fun StatCol(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
