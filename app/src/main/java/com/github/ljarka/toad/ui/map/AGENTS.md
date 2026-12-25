# app/ui/map — AGENTS.md

Calm Deep Forest community photo map (MapLibre + OpenFreeMap OSM vector tiles, ADR-0002) with clustered mushroom photo pins, probability heatmap, and car anchor.

## Files

- `MapScreen.kt` — full-screen MapLibre `AndroidView` with top status-bar gradient, frosted "Warunki grzybowe" heatmap toggle pill at top-start, frosted car pin circle, frosted "Zaplanuj trasę" pill (`onPlanTrip` → `tripPlan`, login-gated, T-017) and soft-white "Rozpocznij spacer" pill at bottom-end (`onStartTrip`, login-gated), dark-forest `ModalBottomSheet`s, moss-ring clusters, and warm-bark photo pins.
- `MapStyles.kt` — shared `OSM_MAP_STYLE_JSON` (Calm Deep Forest vector style on OpenFreeMap `https://tiles.openfreemap.org/planet` — highlights woods/forests, water, and dashed bark forest paths while muting urban roads).
- `ForestMapView.kt` — reusable composable: `MapView` + lifecycle forwarding + OSM style, `onStyleReady(map, style)` callback (used by trip screens); optional `onTouch(MotionEvent)` sees raw touches first (return true to consume; T-017 waypoint drag).
- `MapViewModel.kt` — `MapUiState` (photos, selectedPin, isLoading, showHeatmap, heatmapPoints); `onViewportChanged` debounced 500 ms; `toggleHeatmap` triggers 3×3 grid probability fetch via `ProbabilityRepository`; `selectPin` / `clearSelection` for bottom sheet.
- `ProbabilityHeatLayer.kt` — `updateHeatmapLayer` / `removeHeatmapLayer` helpers; GeoJSON source `probability-heatmap` + `HeatmapLayer` with interpolated color ramp (blue→orange→green).
- `PhotoPinBottomSheet.kt` — `ModalBottomSheet` with photo thumbnail placeholder (🍄), species name, username avatar initial, relative timestamp, caption, approximate-location note (ADR-0009), and "Pokaż szczegóły" button.
- `CarMarkerOverlay.kt` — car pin (T-014): GeoJSON source `car-source` + `SymbolLayer` `car-pin`
  (icon `ic_car_marker`, 1.5×, allowOverlap); `addCarLayer` / `updateCarSource`.

## Car marker (T-014)

- Long-press map → confirmation sheet ("Zaznacz lokalizację samochodu tutaj?" / "Zastąpić poprzednią
  lokalizację?") → `MapViewModel.saveCar`. Tap car pin → info sheet ("Samochód · Zapisany o HH:mm")
  with "Usuń marker". State: `MapViewModel.carPin: StateFlow<CarPinState>` (DataStore, see `data/car/`).
- Car FAB (above trip FAB) → current position via `data/location/CurrentLocationProvider`
  (`saveCarAtCurrentLocation`):
  - no location permission → `RequestMultiplePermissions` (fine + coarse); on grant the location
    component is enabled and the FAB action continues; on denial snackbar suggests long-press;
  - while `CarPinState.Loading` the FAB does nothing — "not loaded yet" must never count as
    "no pin", or a saved car would be overwritten without the replace confirmation;
  - while locating (`carLocating`, up to ~20 s) the FAB shows a spinner and ignores taps;
  - errors come back as `carMessage: StateFlow<CarMessage?>` (survives rotation), shown as a
    snackbar and cleared with `consumeCarMessage()`.

## Architecture

- Photos loaded via `MapRepository.fetchPhotosInBbox` → Supabase `photos_in_bbox` RPC.
- GeoJSON source ID: `photos-source`; layer IDs: `cluster-circles`, `cluster-count`, `photo-pins`.
- Heatmap source ID: `probability-heatmap`; layer ID: `probability-heatmap-layer`.
- Heatmap grid: 3×3 (9 points) evenly spaced within visible viewport bounds. Scores cached aggressively by `ProbabilityRepository`.
- OSM style JSON shared in `MapStyles.kt`; glyphs from `demotiles.maplibre.org`.

## Navigation

Route `"map"` wired in `MainActivity.AppNavGraph`; "Mapa" bottom nav item (second tab, `Icons.Default.Place`).
