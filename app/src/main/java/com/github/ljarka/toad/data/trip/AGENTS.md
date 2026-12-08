# app/data/trip — AGENTS.md

Trip recording data layer (T-013): local GPS waypoints + session state + Supabase persistence.
Architecture rule 6: location only while a trip is active.

## Files

- `TripWaypointEntity.kt` — Room entity `trip_waypoints` (trip_id, lat, lon, alt?, ts epoch ms), index on `trip_id`.
- `TripWaypointDao.kt` — insert, `observeWaypoints(tripId)` Flow, `getWaypoints`, `deleteForTrip`.
- `TripRouteUtils.kt` — pure geometry: haversine `distanceM`, `totalDistanceM`, `elevationGainM`,
  `toLineStringEwkt` (SRID=4326, lon-lat order, downsampled to ≤500 points), `formatDistance`/`formatDuration`.
  Unit-tested in `TripRouteUtilsTest`.
- `TripRecordingManager.kt` — `@Singleton` session StateFlow (`TripSession`: IDLE→RECORDING→PAUSED→ENDED,
  tripId, startedAt, pausedMillis, distanceM). UI sends commands; `TripRecordingService` performs transitions.
  `TripSession.elapsedMillis` excludes pauses (unit-tested in `TripSessionTest`).
- `TripRepository.kt` — `ensureTrip(tripId)` creates the `trips` row early so mid-trip photos satisfy
  the `mushroom_photos.trip_id` FK (T-015); `saveTrip(tripId)` inserts or updates (route EWKT +
  distance_m + ended_at; requires `0004_trip_distance.sql`); `getPhotosForTrip(tripId)` →
  `photos_for_trip` RPC (`0008`, security invoker, RLS applies) → `List<MapPhotoDto>`.
  Waypoints stay local.
- `TripModule.kt` — Hilt provider for `TripWaypointDao` (database lives in `data/species/SpeciesModule`).

## Notes

- Room DB version 4 (`AppDatabase` in `data/species/`); destructive migration fallback re-seeds species.
- `trips.route` geography column existed since `0001_initial_schema.sql`; only `distance_m` is new.
