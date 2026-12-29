# app/data/supabase — AGENTS.md

Supabase Android SDK (`supabase-kt` 3.9.0) integration ([ADR 0001](../../../../../../../../docs/decisions/0001-backend-supabase.md), [ADR 0005](../../../../../../../../docs/decisions/0005-photo-storage.md)).

## Files

- `SupabaseModule.kt` — Hilt `@Singleton` bindings for `SupabaseClient` (`createToadSupabaseClient(...)` installing `Auth`, `Postgrest`, `Storage`, `Realtime`, and `Coil3Integration` on `OkHttp.create()`) and `ImageCacheCleaner` (clears Coil memory + disk caches).
- `SupabaseDtos.kt` — `ProfileDto`, `MushroomPhotoDto` (table DTO), and `MapPhotoDto` (RPC result for `photos_in_bbox`, T-010).
- `MapRepository.kt` — `fetchPhotosInBbox(swLon, swLat, neLon, neLat)` → calls `photos_in_bbox` Supabase RPC; uses `BboxRequest` serializable class as parameter.
- `AuthRepository.kt` — Email/password sign-in, sign-up (username uniqueness check; returns `SignUpOutcome.ConfirmationRequired` when "Confirm email" leaves no session — the `profiles` row then comes only from the `on_auth_user_created` trigger, never a client write as `anon`), sign-out (evicts Coil memory/disk cache via `ImageCacheCleaner`), `AuthErrorCode`-based error mapping, reactive `sessionState`, and `AuthValidator`.
- `ProfileRepository.kt` — Loads `UserProfile` (`profiles` row + `trips` and `mushroom_photos` counts).

## Location privacy (ADR-0009)

- Insert the exact point into `mushroom_photos.location`; a DB trigger stores it in `photo_locations`
  (owner-only) and blurs the public column. Never `upsert` photo rows.
- `photos_in_bbox` / `photos_for_trip` return exact points only for the caller's own photos.
- `Coil3Integration` is installed so images load from the private bucket with the session token.

## Key findings (T-001)

- **Ktor engine:** `ktor-client-okhttp` (`OkHttp.create()`) is required because `ktor-client-android` lacks `WebSocketCapability`, which `Realtime` requires on initialization.
- **Unit testing `Auth` and `Storage` on JVM:** pass `minimalSettings = true` when creating `SupabaseClient` in JVM unit tests (`MemorySessionManager`, `MemoryCodeVerifierCache`, `MemoryResumableCache`) so `multiplatform-settings` does not attempt to access Android `SharedPreferences` without a `Context`.
- **Configuration:** `BuildConfig.SUPABASE_URL` is resolved from `supabase.url` / `SUPABASE_URL`, or constructed from `supabase.project_id` / `SUPABASE_PROJECT_ID` (`https://<id>.supabase.co`). `BuildConfig.SUPABASE_ANON_KEY` reads `supabase.publishable_key` / `SUPABASE_PUBLISHABLE_KEY` (or `supabase.anon_key` / `SUPABASE_ANON_KEY`).
