# app/ui/map — AGENTS.md

Community photo map screen (T-010): MapLibre + OSM raster tiles with clustered mushroom photo pins.
Probability heat layer (T-012): toggle chip adds a heatmap of mushroom probability across the viewport.

## Files

- `MapScreen.kt` — full-screen MapLibre `AndroidView`; OSM tiles via shared style JSON; GeoJSON source with clustering; `CircleLayer` for clusters and single pins; `SymbolLayer` for cluster counts. Lifecycle forwarded via `LifecycleEventObserver`. Location component enabled when permission granted. Tracks `loadedStyle` via `mutableStateOf<Style?>` for heatmap management. `FilterChip` toggle at bottom-left (raised above the FAB); "Rozpocznij wycieczkę" `ExtendedFloatingActionButton` at bottom-right → `onStartTrip` (T-013, login-gated).
- `MapStyles.kt` — shared `OSM_MAP_STYLE_JSON` (raster OSM tiles + glyphs), used by all map screens.
- `ForestMapView.kt` — reusable composable: `MapView` + lifecycle forwarding + OSM style, `onStyleReady(map, style)` callback (used by trip screens).
- `MapViewModel.kt` — `MapUiState` (photos, selectedPin, isLoading, showHeatmap, heatmapPoints); `onViewportChanged` debounced 500 ms; `toggleHeatmap` triggers 3×3 grid probability fetch via `ProbabilityRepository`; `selectPin` / `clearSelection` for bottom sheet.
- `ProbabilityHeatLayer.kt` — `updateHeatmapLayer` / `removeHeatmapLayer` helpers; GeoJSON source `probability-heatmap` + `HeatmapLayer` with interpolated color ramp (blue→orange→green).
- `PhotoPinBottomSheet.kt` — `ModalBottomSheet` with photo thumbnail placeholder (🍄), species name, username avatar initial, relative timestamp, caption, and "Pokaż szczegóły" button.
- `CarMarkerOverlay.kt` — car pin (T-014): GeoJSON source `car-source` + `SymbolLayer` `car-pin`
  (icon `ic_car_marker`, 1.5×, allowOverlap); `addCarLayer` / `updateCarSource`.
- `MapStyles.kt` — shared `OSM_MAP_STYLE_JSON` (raster OSM tiles + glyphs), used by all map screens.
- `ForestMapView.kt` — reusable composable: `MapView` + lifecycle forwarding + OSM style, `onStyleReady(map, style)` callback (used by trip screens).

## Car marker (T-014)

- Long-press map → confirmation sheet ("Zaznacz lokalizację samochodu tutaj?" / "Zastąpić poprzednią
  lokalizację?") → `MapViewModel.saveCar`. Tap car pin → info sheet ("Samochód · Zapisany o HH:mm")
  with "Usuń marker". Car FAB (above trip FAB) saves current GPS (`saveCarAtCurrentLocation`,
  snackbar when no fix). State in `MapViewModel.carLocation` (DataStore, see `data/car/`).

## Architecture

- Photos loaded via `MapRepository.fetchPhotosInBbox` → Supabase `photos_in_bbox` RPC.
- GeoJSON source ID: `photos-source`; layer IDs: `cluster-circles`, `cluster-count`, `photo-pins`.
- Heatmap source ID: `probability-heatmap`; layer ID: `probability-heatmap-layer`.
- Heatmap grid: 3×3 (9 points) evenly spaced within visible viewport bounds. Scores cached aggressively by `ProbabilityRepository`.
- OSM style JSON shared in `MapStyles.kt`; glyphs from `demotiles.maplibre.org`.

## Navigation

Route `"map"` wired in `MainActivity.AppNavGraph`; "Mapa" bottom nav item (second tab, `Icons.Default.Place`).
