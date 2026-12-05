# app/data/location — AGENTS.md

One-shot "where am I right now" for foreground actions (first user: T-014 car FAB).

## Files

- `CurrentLocationProvider.kt` — `hasPermission()` (fine **or** coarse) and
  `suspend currentLocation(): CurrentLocationResult` (`Fix(lat, lon)` / `NoPermission` / `NoFix`).
  `LOCATION_PERMISSIONS` = array to pass to `RequestMultiplePermissions`.
  Pure helper `freshest(candidates, nowNanos, maxAgeMs)` — unit-tested in `FreshestLocationTest`.

## Rules

- **Never return a stale fix.** `getLastKnownLocation` is used only if younger than `MAX_FIX_AGE_MS`
  (2 min, compared on `elapsedRealtimeNanos`, so wall-clock changes don't matter); the newest
  across GPS/network wins. Otherwise a single current fix is requested via
  `LocationManagerCompat.getCurrentLocation` — GPS (15 s timeout), then network (5 s).
- One-shot only: nothing keeps listening after the call returns or is cancelled
  (root AGENTS.md rule 6 — no background location).
- Uses platform `LocationManager` (no Play Services dependency).
