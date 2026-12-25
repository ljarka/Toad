# 0009 — Blurred public locations, private photo bucket

Status: Accepted · Date: 2026-12-25 · Supersedes the "RLS" and public-URL parts of [0005](0005-photo-storage.md)

## Context

UX-SPEC §4.1 promises that exact find locations are never public, but the feed table, the map RPC and
Realtime returned them to anyone, guests included. The `mushroom-photos` bucket was public, so files of
private photos could be listed and downloaded without an account.

## Decision

- **The database blurs, not the app.** Clients keep sending the exact point. A trigger moves it to
  `photo_locations` (RLS: photo owner only) and leaves a blurred point in `mushroom_photos.location`,
  so table reads, RPCs and Realtime are all safe, also for older app versions.
- **Blur = random point inside a fixed grid cell** (0.2° × 0.3°, about 22 × 20 km in Poland), drawn once
  per photo. Noise around the true point would average out over several photos of one spot; the cell
  does not. A random point instead of the centre keeps map pins from stacking.
- **Owners see their own exact points** through `photos_in_bbox` / `photos_for_trip`.
- **The bucket is private.** A file is readable by its owner, or by anyone (guests too, ADR 0008) when a
  public photo row *of the same owner* points at it. The app loads images with
  `authenticatedStorageItem` through supabase-kt's `Coil3Integration`.

## Consequences

- Rollout order: release and install the app first, then apply `0011`. App ≤ v0.8.0 shows no photos
  after `0011`.
- Another user's pin can be up to about 30 km from the find; the UI says the place is approximate.
- Locations and files read before `0011` cannot be recalled; CDN copies of public files may live until
  their cache expires.
- Do not `upsert` into `mushroom_photos`: `EXCLUDED.location` is already blurred.
- A trip the owner marks public still exposes its exact `route` (`trips` RLS). Not covered here.
