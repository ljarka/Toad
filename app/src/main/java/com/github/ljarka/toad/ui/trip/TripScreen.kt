package com.github.ljarka.toad.ui.trip

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.github.ljarka.toad.data.supabase.MapPhotoDto
import com.github.ljarka.toad.data.trip.PlannedRoute
import com.github.ljarka.toad.data.trip.TripRouteUtils
import com.github.ljarka.toad.data.trip.TripSession
import com.github.ljarka.toad.data.trip.TripStatus
import com.github.ljarka.toad.data.trip.TripWaypointEntity
import com.github.ljarka.toad.ui.map.ForestMapView
import kotlinx.coroutines.delay
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.sources.GeoJsonSource

/**
 * Active trip screen (T-013): start/pause/resume/stop recording, live route polyline,
 * distance and elapsed time. Requires login (gated by `requireLogin` in MainActivity).
 */
@Composable
fun TripScreen(
    onTripEnded: (tripId: String, planId: String?) -> Unit,
    onBack: () -> Unit,
    onAddPhoto: (String) -> Unit = {},
    onPlanRoute: () -> Unit = {},
    viewModel: TripViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val session by viewModel.session.collectAsState()
    val selectedPlan by viewModel.selectedPlan.collectAsState()
    val plans by viewModel.plans.collectAsState()
    val plansLoading by viewModel.plansLoading.collectAsState()

    // Refresh saved plans on entry and when returning from the plan editor (T-017).
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && viewModel.session.value.status == TripStatus.IDLE) {
                viewModel.loadPlans()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val waypoints by viewModel.waypoints.collectAsState()
    val photos by viewModel.photos.collectAsState()
    var permissionDenied by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        if (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            permissionDenied = false
            viewModel.start(context)
        } else {
            permissionDenied = true
        }
    }

    fun startWithPermissionCheck() {
        val fineGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (!fineGranted) {
            val permissions = buildList {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
                if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
            }.toTypedArray()
            permissionLauncher.launch(permissions)
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
            return
        }
        viewModel.start(context)
    }

    // Hand the finished trip over to the detail screen, then clear the session.
    LaunchedEffect(session.status) {
        if (session.status == TripStatus.ENDED) {
            val tripId = session.tripId
            if (tripId != null) onTripEnded(tripId, selectedPlan?.id)
            viewModel.reset()
        }
    }

    when (session.status) {
        TripStatus.IDLE -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Wyprawa", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Aplikacja nagrywa Twoją trasę GPS w czasie wędrówki po lesie. " +
                        "Nagrywanie działa tylko podczas aktywnej wycieczki.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
                if (permissionDenied) {
                    Text(
                        "Bez uprawnień do lokalizacji nie można nagrać trasy.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                TripPlanPicker(
                    plans = plans,
                    selected = selectedPlan,
                    isLoading = plansLoading,
                    onSelect = viewModel::selectPlan,
                    onDelete = viewModel::deletePlan,
                    onNewPlan = onPlanRoute,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
                Button(onClick = { startWithPermissionCheck() }) {
                    Text("Rozpocznij wycieczkę")
                }
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    Text("Wróć")
                }
            }
        }
        TripStatus.RECORDING, TripStatus.PAUSED -> {
            ActiveTripContent(
                session = session,
                plan = selectedPlan?.points.orEmpty(),
                waypoints = waypoints,
                photos = photos,
                onPause = { viewModel.pause(context) },
                onResume = { viewModel.resume(context) },
                onStop = { viewModel.stop(context) },
                onAddPhoto = { session.tripId?.let(onAddPhoto) },
                onRefreshPhotos = viewModel::refreshPhotos,
            )
        }
        TripStatus.ENDED -> {
            // LaunchedEffect above navigates away immediately.
            Box(modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun ActiveTripContent(
    session: TripSession,
    plan: List<Pair<Double, Double>>,
    waypoints: List<TripWaypointEntity>,
    photos: List<MapPhotoDto>,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onAddPhoto: () -> Unit,
    onRefreshPhotos: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isPaused = session.status == TripStatus.PAUSED
    var routeSource by remember { mutableStateOf<GeoJsonSource?>(null) }
    var planSource by remember { mutableStateOf<GeoJsonSource?>(null) }
    var photosSource by remember { mutableStateOf<GeoJsonSource?>(null) }
    var tripMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var cameraInitialized by remember { mutableStateOf(false) }
    var selectedPhoto by remember { mutableStateOf<MapPhotoDto?>(null) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    val currentPhotos by rememberUpdatedState(photos)

    // Pick up photos uploaded while the upload screen was on top.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) onRefreshPhotos()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(photos, photosSource) {
        val source = photosSource ?: return@LaunchedEffect
        updateTripPhotos(source, photos)
    }

    LaunchedEffect(tripMap) {
        val map = tripMap ?: return@LaunchedEffect
        map.addOnMapClickListener { latLng ->
            val features = map.queryRenderedFeatures(
                map.projection.toScreenLocation(latLng), TRIP_PHOTOS_LAYER_ID,
            )
            val id = features.firstOrNull()?.getStringProperty("id")
            val hit = currentPhotos.firstOrNull { it.id == id }
            if (hit != null) {
                selectedPhoto = hit
                true
            } else {
                false
            }
        }
    }

    // Recompute elapsed time every second while recording.
    LaunchedEffect(isPaused) {
        while (!isPaused) {
            now = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    LaunchedEffect(plan, planSource) {
        val source = planSource ?: return@LaunchedEffect
        updatePlannedRoute(source, plan)
    }

    LaunchedEffect(waypoints, routeSource) {
        val source = routeSource ?: return@LaunchedEffect
        updateTripRoute(source, waypoints)
    }

    // Deterministic street-level centering on the first fix; TRACKING alone kept the
    // default world center after a programmatic zoom change.
    LaunchedEffect(waypoints, tripMap) {
        val map = tripMap ?: return@LaunchedEffect
        if (!cameraInitialized && waypoints.isNotEmpty()) {
            val last = waypoints.last()
            map.moveCamera(
                org.maplibre.android.camera.CameraUpdateFactory.newLatLngZoom(
                    org.maplibre.android.geometry.LatLng(last.lat, last.lon), 15.0,
                ),
            )
            cameraInitialized = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ForestMapView(modifier = Modifier.fillMaxSize()) { map, style ->
            // Plan first so the recorded track draws on top of the dashed plan line.
            planSource = addPlannedRouteLayer(style).also { updatePlannedRoute(it, plan) }
            routeSource = addTripRouteLayer(style)
            photosSource = addTripPhotosLayer(style)
            tripMap = map
            enableTripLocationComponent(context, map, style)
            runCatching { map.locationComponent.zoomWhileTracking(15.0) }
        }

        FloatingActionButton(
            onClick = onAddPhoto,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 88.dp),
        ) {
            Icon(Icons.Default.Add, contentDescription = "Dodaj zdjęcie do trasy")
        }

        Card(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    TripRouteUtils.formatDistance(session.distanceM),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    TripRouteUtils.formatDuration(session.elapsedMillis(now)),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (isPaused) {
                    Text(
                        "Wstrzymano",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = if (isPaused) onResume else onPause,
                modifier = Modifier.weight(1f),
            ) {
                Text(if (isPaused) "Wznów" else "Pauza")
            }
            Button(
                onClick = onStop,
                modifier = Modifier.weight(1f),
            ) {
                Text("Zakończ")
            }
        }
    }

    selectedPhoto?.let { photo ->
        TripPhotoSheet(photo = photo, onDismiss = { selectedPhoto = null })
    }
}

@Suppress("MissingPermission")
private fun enableTripLocationComponent(context: Context, map: MapLibreMap, style: Style) {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        != PackageManager.PERMISSION_GRANTED
    ) return
    runCatching {
        val lc = map.locationComponent
        lc.activateLocationComponent(
            LocationComponentActivationOptions.builder(context, style).build(),
        )
        lc.isLocationComponentEnabled = true
        lc.cameraMode = CameraMode.TRACKING
        lc.renderMode = RenderMode.COMPASS
    }
}
