# app/ui/photo — AGENTS.md

Photo upload with GPS + species tag (T-009). Login-gated via `requireLogin("photoUpload")` (ADR-0008).

## Files

- `PhotoUploadScreen.kt` — image source sheet (camera / gallery), GPS label, species picker sheet,
  caption, public toggle, "Opublikuj". Camera flow: permission → `createTempPhotoUri` (FileProvider) →
  `TakePicture`. **Keep `tempCameraUri` until the result callback reads it** — a separate
  `cameraLaunchRequested` flag triggers the launch; clearing the URI at launch time drops the photo
  (bug fixed 2026-12-05, v0.3.1).
- `PhotoUploadViewModel.kt` — form state, last-known location via `LocationManager`, species FTS search,
  upload via `PhotoRepository` (resize 1920/400, strip EXIF per ADR-0005). With `tripId` (SavedStateHandle,
  T-015): `TripRepository.ensureTrip` before insert (FK), `is_public = false` (inherits trip privacy).
- `PhotoUrls.kt` — shared `photoPublicUrl(storagePath)` (public Storage URL, URL-encoded segments);
  used by feed cards and trip photo strip/sheet.

## Notes

- 42501 from Postgrest is mapped to a Polish hint pointing at `0005_api_grants.sql` (see `PhotoRepository`).
- Realtime feed prepend needs `supabase_realtime` publication on `mushroom_photos` (`0007`).
