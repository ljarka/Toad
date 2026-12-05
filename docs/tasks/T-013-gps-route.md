# T-013 — GPS route recording

**Status:** in-progress (`da9924f` implemented; manual E2E verification pending — see below)  
**Phase:** Etap 7  
**Depends on:** T-002, T-005

## Goal

Record a GPS track during a forest trip. Display it in real-time on the map as a polyline.
Save the route to Supabase when the user ends the trip.

## Design

### Trip session lifecycle

States: `IDLE → RECORDING → PAUSED → ENDED`

Managed by `TripRecordingService` (foreground service), using Android's `LocationManager` (consistent with T-009, no Play Services dependency):
```kotlin
class TripRecordingService : Service() {
    // Request GPS updates every 5_000 ms or 5 m minimum distance via LocationManager

    fun startRecording() { /* request updates, persist to Room */ }
    fun pause() { /* stop location updates, keep session open */ }
    fun resume() { /* restart location updates */ }
    fun stop() { /* stop updates, save final route to Supabase */ }
}
```

Persistent notification: "Nagrywanie trasy · 1.2 km · 00:14:33" — updated every 30s.

### Route storage

Room table `trip_waypoints`:
```sql
CREATE TABLE trip_waypoints (
    id      INTEGER PRIMARY KEY AUTOINCREMENT,
    trip_id TEXT NOT NULL,
    lat     REAL NOT NULL,
    lon     REAL NOT NULL,
    alt     REAL,
    ts      INTEGER NOT NULL  -- epoch ms
);
```

### Map overlay

`TripMapOverlay.kt` reads waypoints from Room (Flow), draws polyline:
```kotlin
val waypoints by viewModel.waypoints.collectAsState()

LaunchedEffect(waypoints) {
    val coords = waypoints.map { Point.fromLngLat(it.lon, it.lat) }
    style.getSourceAs<GeoJsonSource>("trip-route")
        ?.setGeoJson(LineString.fromLngLats(coords))
}
```

Polyline style: width 4dp, color Primary, opacity 0.85.

### Trip detail screen

After ending a trip:
- Map with route polyline (static, not live)
- Stats: distance, duration, elevation gain (from alt field)
- Photos attached to route (T-015)
- "Zapisz wycieczkę" button → save to Supabase `trips` table

Supabase `trips` schema addition:
```sql
ALTER TABLE trips ADD COLUMN route geography(LineString, 4326);
ALTER TABLE trips ADD COLUMN distance_m FLOAT;
```

### Permissions
```xml
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION"/>
<uses-permission android:name="android.permission.FOREGROUND_SERVICE"/>
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_LOCATION"/>
```
Request at runtime with Accompanist permissions before starting the service.

### New files
- `service/TripRecordingService.kt`
- `data/trip/TripWaypointDao.kt` + `TripWaypointEntity.kt`
- `ui/trip/TripMapOverlay.kt`
- `ui/trip/TripViewModel.kt`

## Acceptance criteria

- [x] Location updates start when user taps "Rozpocznij wycieczkę" (E2E emulator 2026-12-05)
- [ ] Polyline updates in real-time as user moves (waypoints→overlay flow exercised; visual check of the
      live line at street zoom pending — zoom fix shipped in v0.3.1, emulator was busy with another project)
- [x] Persistent notification shows distance and elapsed time (dumpsys: "Nagrywanie trasy", 351 m · 00:00:32)
- [ ] Foreground service survives screen off for at least 30 minutes (not tested yet)
- [x] Route saves to Supabase when user ends the trip (`trips` row `ce376811…`, 5 route points, 351.69 m)
- [x] Distance and duration correctly calculated (`TripRouteUtilsTest`, `TripSessionTest` + E2E)

## E2E log (2026-12-05, emulator + direct DB access via scripts/db.sh)

- DB repaired directly: pooler connection (eu-central-1), `0005` grants, `0006` profiles backfill +
  trigger, `0007` realtime publication. Test account seeded confirmed (`toad.e2e@example.com`).
- Login → Mapa → FAB → permissions → recording with `adb emu geo fix` ×5 → stats 351 m / 00:00:32 →
  notification verified → Zakończ → detail (polyline + stats) → "Zapisz wycieczkę" → row in `trips`.
- Photo upload path verified at API level with the test user's JWT: storage upload 200 +
  `mushroom_photos` insert 200 (the reported "permission denied" / FK errors are gone); test artifacts deleted.
- Found & fixed a real T-009 bug: `tempCameraUri` was cleared right after launching the camera, so the
  TakePicture result never reached the state (camera photos silently dropped). Fixed in v0.3.1.

## Implementation notes (`da9924f`)

- `data/trip/`: `TripWaypointEntity` + `TripWaypointDao` (Room v4, schema `4.json`),
  `TripRouteUtils` (haversine, elevation gain, EWKT LineString with 500-point downsampling),
  `TripRecordingManager` (singleton session StateFlow), `TripRepository` (save to `trips`), `TripModule`.
- `service/TripRecordingService`: foreground service (`FOREGROUND_SERVICE_TYPE_LOCATION`),
  `LocationManager` GPS 5 s / 5 m, notification "Nagrywanie trasy · …" refreshed every 30 s,
  pause/resume excludes paused time from elapsed.
- `ui/trip/`: `TripScreen` (start/pauza/wznów/zakończ + live polyline + stats),
  `TripDetailScreen` (static route, stats, "Zapisz wycieczkę"), `TripMapOverlay`
  (source `trip-route`, 4dp `#2E5E3A` line, opacity 0.85).
- `ui/map/`: shared `OSM_MAP_STYLE_JSON` (`MapStyles.kt`) + `ForestMapView` composable;
  map screen FAB "Rozpocznij wycieczkę" → `requireLogin("trip")` (ADR-0008).
- Migration `0004_trip_distance.sql` adds `trips.distance_m` (`route` already existed in 0001).
- A parallel implementation from another session (`bc95b3c`, marked done in `358fdf2`) was merged
  and superseded by this one: its `TripSessionManager` duplicate removed, its `duration_ms` insert
  dropped (column never existed in the schema); its `ToadApp` notification-channel creation kept.

## Remaining manual verification (blocked on external steps)

1. **Apply `supabase/migrations/0004_trip_distance.sql`** in the Supabase SQL Editor
   (no CLI configured). Until then, saving a trip fails on the missing `distance_m` column.
2. **Confirmed test account** — "Confirm email" is enabled; register + click the e-mail link.
3. Emulator E2E: log in → Mapa → "Rozpocznij wycieczkę" → grant location/notification permissions →
   `adb emu geo fix <lon> <lat>` a few times → verify polyline + notification → Zakończ →
   detail stats → "Zapisz wycieczkę" → row in `trips`.
4. Screen-off endurance (30 min) with a real device or emulator battery settings.

Verified so far: `./scripts/verify.sh --quick` green (lint, unit tests, Paparazzi);
emulator smoke test: guest opens feed ("Zaloguj się" in top bar), map FAB routes guest to
`LoginScreen` with `returnRoute=trip`.
