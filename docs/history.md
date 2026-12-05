# Toad — History

| Date | Task | Description |
|---|---|---|
| 2026-12-05 | T-013 | Full E2E closed: live polyline at street zoom, pause/resume, 30 min screen-off endurance (service alive, "2.3 km · 00:31:25"); task done |
| 2026-12-05 | T-014 | Car location marker: DataStore pin, long-press + FAB save, replace confirmation, info/delete sheets, restart persistence — all E2E verified (`6211d4c`); release `v0.4.0` (`toad-v0.4.0.apk`) |
| 2026-12-05 | — | Direct DB repair via `scripts/db.sh` (pooler eu-central-1): applied 0005 grants / 0006 profiles backfill + trigger / 0007 realtime publication; seeded confirmed test account; E2E trip recording → save to `trips` verified; photo upload verified at API level (storage 200 + insert 200) |
| 2026-12-05 | T-009 | Fix camera photo race (`tempCameraUri` cleared before TakePicture result) + trip live-map street zoom; release `v0.3.1` (`toad-v0.3.1.apk`, versionCode 70) |
| 2026-12-04 | T-018 | Release `v0.3.0` (`toad-v0.3.0.apk`): browse-first guest mode (T-005) + GPS trip recording (T-013); tag on merge commit `a6d5fdc`, Release workflow green |
| 2026-12-04 | — | Merged parallel T-013 implementation from another session (`bc95b3c`/`358fdf2`): kept the tested local implementation (detail screen, tests, migration 0004, browse-first integration), removed duplicate `TripSessionManager`, kept `ToadApp` notification-channel creation (`a6d5fdc`) |
| 2026-12-04 | T-013 | GPS trip recording: `TripRecordingService` (foreground, LocationManager 5 s/5 m, 30 s notification), Room v4 `trip_waypoints`, `TripRecordingManager` session, live polyline + trip detail with stats and Supabase save, map FAB entry gated by `requireLogin`, migration `0004_trip_distance.sql`, unit tests (`da9924f`) |
| 2026-12-04 | T-005 | Browse-first guest mode (ADR-0008): single nav graph starting at `home`, "Zaloguj się" in feed top bar for guests, `requireLogin(...)` gates photo upload/profile with `login?returnRoute=...`, sign-in returns to `returnRoute`, sign-out returns to feed (`41cbe12`) |
| 2026-11-27 | T-012 | Probability display on home + map: `ProbabilityGauge` (animated Canvas arc), `ProbabilityCard` with label/score/expandable factor breakdown, `ProbabilityHeatLayer` on map with 3×3 grid viewport sampling and toggle chip (`8a74702`) |
|---|---|---|
| 2026-11-11 | T-002 | MapLibre + GPS track recording spike: OSM tiles, location component, polyline track, car marker, photo clustering — verified compiles with MapLibre 11.8.0 |
| 2026-11-11 | T-004, T-018 | App skeleton (Gradle 9.8.2, AGP 9.5, Compose, Hilt, Paparazzi, `scripts/verify.sh`), GitHub Actions CI + signed release pipeline, and published first signed release `v0.1.0` (`toad-v0.1.0.apk`) for Obtainium (`00baedd`) |
| 2026-11-11 | T-003, T-004 | Verified Open-Meteo `archive-api.open-meteo.com/v1/archive` (~143 ms) and `api.open-meteo.com/v1/forecast` (~163 ms) for Warsaw (`52.2, 21.0`, 0 nulls over 14 days); added `WeatherApiService`, DTOs, Hilt `WeatherModule`, unit tests, `supabase/migrations/0001_initial_schema.sql`, `.github/dependabot.yml`, `app/AGENTS.md` (`974fc85`) |
| 2026-11-11 | T-001 | Integrated `supabase-kt` 3.9.0 (`auth-kt`, `postgrest-kt`, `storage-kt`, `realtime-kt`) with `ktor-client-okhttp` 3.6.0 (`OkHttp.create()` required for `Realtime` WebSockets); added `SupabaseModule`, `ProfileDto`, `MushroomPhotoDto`, and `SupabaseClientTest` (`94e42af`) |
| 2026-11-11 | T-005 | Auth flow (`LoginScreen`, `RegisterScreen`, `ProfileScreen`, `AuthViewModel`, `ProfileViewModel`, `AuthRepository`, `ProfileRepository`), `0002_auth_trigger.sql`, unit tests (`AuthRepositoryTest`) and Paparazzi screenshots (`AuthScreenshotTest`) (`71170f2`) |
| 2026-11-11 | — | Docs consistency after agent handover: fixed stale commit hashes (amended/rebased commits) in task files, queue and history; removed outdated root `STATUS.md` (duplicate of `docs/STATUS.md`) |
| 2026-11-11 | — | Fix sign-up: with "Confirm email" on, the post-signup `profiles` upsert ran as `anon` and failed RLS, so registration reported an error; now `ConfirmationRequired` is shown, Supabase `error_code`s (`email_address_not_authorized`, `user_already_exists`, `weak_password`, rate limits) map to specific messages |
| 2026-11-13 | T-006 | Species database: Room v2 + FTS4 (`SpeciesEntity`, `SpeciesFts`, `SpeciesDao`, `SpeciesSeeder`) seeded with 25 Polish species from `assets/species.json` (`d13200a`) |
| 2026-11-16 | T-007 | Species guide UI: `SpeciesListScreen`, `SpeciesDetailScreen`, `SpeciesViewModel` with FTS search, season/edibility/habitat filters (`72209d9`) |
| 2026-11-16 | — | Added `UX-SPEC.md` + mockups, `ADR-0008` (browse-first guest mode), and `0003_species_sync_and_map_rpc.sql` (`85e9af7`, `73287a6`) |
