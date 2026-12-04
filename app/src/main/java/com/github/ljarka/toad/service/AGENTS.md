# app/service — AGENTS.md

Android services. Currently only trip recording (T-013).

## Files

- `TripRecordingService.kt` — `@AndroidEntryPoint` foreground service, type `location`
  (`FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_LOCATION` + `POST_NOTIFICATIONS` in manifest).
  `LocationManager` GPS updates every 5 s / 5 m (no Play Services, consistent with T-009).
  Actions: `START` (extra `trip_id`), `PAUSE`, `RESUME`, `STOP` — sent via `TripRecordingManager`.
  Each fix → Room `trip_waypoints` insert + running distance update; persistent notification
  "Nagrywanie trasy · <dist> · <HH:MM:SS>" refreshed every 30 s (channel `trip_recording`, LOW importance).
  `START_NOT_STICKY`; stops foreground + self on STOP; session transitions to ENDED for the detail screen.

## Rules

- Never request location outside an active trip (architecture rule 6); no WorkManager for location.
- Service checks `ACCESS_FINE_LOCATION` before `startForeground` and stops itself if missing.
