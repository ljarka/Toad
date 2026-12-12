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
- `PlannedTripRepository.kt` — T-017 plans (`planned_trips`, `0009_planned_trips.sql`, owner-only RLS):
  `fetchMyPlans`, `fetchPlan`, `createPlan(title, points)` (EWKT insert, client UUID), `deletePlan`.
  `PlannedRoute(id, title, points: List<(lat, lon)>, createdAt)`.
- `TripRecordingManager.selectedPlan` / `selectPlan` — plan the next/current trip follows (dashed overlay);
  cleared by `reset()` after the ENDED trip is handed to `tripDetail/{tripId}?planId=`.
  `saveTrip(tripId, plannedTripId = …)` stores `trips.planned_trip_id`.
- `TripModule.kt` — Hilt provider for `TripWaypointDao` (database lives in `data/species/SpeciesModule`).

## Notes

- **PostgREST returns `geography` columns as hex EWKB**, not EWKT. Always decode routes with
  `TripRouteUtils.parseRoute` (EWKB hex or EWKT); `parseLineStringEwkt` alone returns nothing for
  server data (this broke the T-016 history map until T-017). Tested in `TripPlanGeometryTest`.
- Plan compliance: `TripRouteUtils.planCompliancePercent(track, plan)` = % of track points within
  `PLAN_TOLERANCE_M` (100 m) of the plan polyline (point-to-segment, local equirectangular).

- Room DB version 4 (`AppDatabase` in `data/species/`); destructive migration fallback re-seeds species.
- `trips.route` geography column existed since `0001_initial_schema.sql`; only `distance_m` is new.
