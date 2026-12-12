package com.github.ljarka.toad.ui.map

import android.annotation.SuppressLint
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

/**
 * MapLibre view with the shared OSM style and lifecycle forwarding (ADR-0002).
 * [onStyleReady] is invoked once the map and style are loaded.
 * [onTouch] sees raw touches before the map's gestures; return true to consume (T-017 waypoint drag).
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
internal fun ForestMapView(
    modifier: Modifier = Modifier,
    onTouch: ((MotionEvent) -> Boolean)? = null,
    onStyleReady: (MapLibreMap, Style) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapView = remember { MapView(context) }
    val currentOnStyleReady by rememberUpdatedState(onStyleReady)
    val currentOnTouch by rememberUpdatedState(onTouch)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AndroidView(
        factory = { _ ->
            mapView.apply {
                if (onTouch != null) {
                    setOnTouchListener { _, event -> currentOnTouch?.invoke(event) ?: false }
                }
                getMapAsync { map ->
                    map.setStyle(Style.Builder().fromJson(OSM_MAP_STYLE_JSON)) { style ->
                        currentOnStyleReady(map, style)
                    }
                }
            }
        },
        modifier = modifier,
    )
}
