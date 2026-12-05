# app/data/car — AGENTS.md

Car parking marker persistence (T-014). Local-only, per-device convenience — no Supabase sync.

## Files

- `CarLocationRepository.kt` — `CarLocation(lat, lon, savedAt)` + DataStore Preferences (`car_prefs`:
  `car_lat`, `car_lon`, `car_saved_at`). `carLocation: Flow<CarLocation?>`, `save(lat, lon)`, `clear()`.
  Survives app restarts; single pin per device (save replaces).

## Notes

- DataStore dependency: `androidx.datastore:datastore-preferences` (version catalog `datastore`).
- Consumed by `MapViewModel.carPin` (`CarPinState.Loading` until DataStore answers) and rendered by
  `ui/map/CarMarkerOverlay.kt`. Current-position fixes for the FAB come from `data/location/`.
