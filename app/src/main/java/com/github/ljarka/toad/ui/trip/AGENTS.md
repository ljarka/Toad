# app/ui/trip — AGENTS.md

Active trip recording and finished-trip detail (T-013). Login required — entry via
`requireLogin("trip")` from the map FAB (ADR-0008).

## Files

- `TripScreen.kt` — IDLE: intro + "Rozpocznij wycieczkę" (runtime location + notification permissions
  via `RequestMultiplePermissions`). RECORDING/PAUSED: `ForestMapView` with live polyline,
  distance/elapsed card (1 s ticker), Pauza/Wznów + Zakończ. ENDED: hands tripId to detail, resets session.
  Live map starts at zoom 15 (`CameraMode.TRACKING` follows fixes but keeps the current zoom).
- `TripViewModel.kt` — session from `TripRecordingManager`; waypoints via
  `flatMapLatest(tripId) → TripWaypointDao.observeWaypoints`.
- `TripDetailScreen.kt` — static route map (camera fit to bounds), stats (dystans / czas / przewyższenie),
  "Zapisz wycieczkę" → `TripRepository.saveTrip`; snackbar errors; "Zapisano ✓" state.
- `TripDetailViewModel.kt` — loads waypoints by `tripId` (SavedStateHandle), computes stats, save state.
- `TripMapOverlay.kt` — GeoJSON source `trip-route` + `LineLayer` `trip-route-line`
  (4dp, `#2E5E3A` Primary, opacity 0.85, round cap/join); `updateTripRoute` clears with an empty
  FeatureCollection when <2 points.
- `TripPhotosOverlay.kt` — photo pins (T-015): source `trip-photos` + `CircleLayer` `trip-photo-pins`
  (cap-brown `#8B5A2B`, white stroke); features carry `id` for tap hit-testing.
- `TripPhotoStrip.kt` — `LazyRow` of Coil thumbnails (96dp) + species + time, sorted by taken_at.
- `TripPhotoSheet.kt` — photo detail `ModalBottomSheet`: Coil image, species, caption, GPS, timestamp.
- `TripViewModel.kt` — session from `TripRecordingManager`; waypoints via
  `flatMapLatest(tripId) → TripWaypointDao.observeWaypoints`; `photos` polled every 15 s while
  recording + `refreshPhotos()` on resume/return from upload.
- `TripDetailViewModel.kt` — loads waypoints by `tripId` (SavedStateHandle), computes stats, save state,
  loads trip photos + `selectedPhoto` for the sheet.

## Trip planning (T-017)

- `TripPlanScreen.kt` / `TripPlanViewModel.kt` — route `tripPlan` (login-gated): tap map = append
  waypoint, drag a waypoint to move it (`ForestMapView(onTouch=…)` consumes touches that start on a
  `trip-plan-point` feature, so the map does not pan), Cofnij / Wyczyść, "Zapisz plan" with optional
  title → `PlannedTripRepository.createPlan` → becomes `TripRecordingManager.selectedPlan`. Camera
  starts on Poland and flies to a fresh `CurrentLocationProvider` fix.
- `TripPlanPicker.kt` — IDLE trip screen card: "Bez planu" / saved plans (radio), delete with
  confirmation, "Nowy plan". Plans reload on every ON_RESUME while IDLE.
- `TripPlanOverlay.kt` — source `trip-plan` + `LineLayer` `trip-plan-line` (dashed, `#4A90D9`);
  editor-only `trip-plan-points` circles + number labels; `PlanComplianceText`. Add the plan layer
  **before** `addTripRouteLayer` so the track draws on top.
- Plan overlay on: recording screen, post-trip detail (`tripDetail/{tripId}?planId=`), history detail
  (via `trips.planned_trip_id`); both details show "Zgodność z planem X%".

## Navigation

Routes `"trip"` and `"tripDetail/{tripId}"` in `MainActivity.AppNavGraph`; both guarded by session state.
Photo FAB on the recording screen opens `"photoUpload?tripId=…"` (T-015); trip history list with T-016.
