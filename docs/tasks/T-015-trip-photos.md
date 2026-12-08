# T-015 — Trip photos attached to route

**Status:** done (E2E 2026-12-08)  
**Phase:** Etap 7  
**Depends on:** T-009, T-013

## Goal

Attach found-mushroom photos to the active trip. Show them as pins on the trip route map.

## Design

### During a trip
- FAB on the trip recording screen: photo button
- Tapping it opens the same photo upload flow from T-009 (camera or gallery)
- Photo is saved with `trip_id` FK → `mushroom_photos.trip_id`
- Photo pin appears on the map immediately (linked to current GPS position)

DB change:
```sql
ALTER TABLE mushroom_photos ADD COLUMN trip_id UUID REFERENCES trips(id);
```

### Trip detail screen
Show all trip photos as small pins on the route map. Tapping a pin:
- Opens photo detail bottom sheet (same as T-010 community map)
- Shows: photo, species, GPS coordinates, timestamp

Below the map: horizontal scrollable photo strip (LazyRow), sorted by timestamp.

### Visibility
Photos attached to a trip inherit the trip's privacy:
- If `trips.is_public = true` → photos with `trip_id` can be shown on community map
- If private → visible only to the owner

### New files / changes
- `ui/trip/TripPhotosOverlay.kt` — renders photo pins on trip map
- `ui/trip/TripPhotoStrip.kt` — horizontal photo scrollbar
- `data/trip/TripRepository.kt` — add `getPhotosForTrip(tripId): Flow<List<MushroomPhoto>>`

## Acceptance criteria

- [x] Camera button visible during active trip recording (FAB "+" on trip screen)
- [x] Photo saved with correct `trip_id` (DB: `d06ff194…` → trip `baef97d0…`, `is_public=false`)
- [x] Photo pin appears on map at correct GPS position (live trip map, brown pin)
- [x] Trip detail screen shows all attached photos on route (pin + strip)
- [x] Photo strip scrollable below the map (LazyRow, Coil thumbnails)
- [x] Tapping a pin opens photo detail sheet (also from strip; photo, species, GPS, timestamp)

## Implementation notes

- `mushroom_photos.trip_id` existed since 0001; no schema change needed. `0008_photos_for_trip_rpc.sql`
  adds the read RPC (security invoker → RLS applies).
- `TripRepository.ensureTrip` creates the `trips` row before the first mid-trip photo insert (FK);
  `saveTrip` updates that row instead of inserting a duplicate.
- Trip photos are forced private (`is_public=false`), inheriting trip privacy; upload screen shows
  a privacy note instead of the public toggle.
- Detail camera fit moved to `LaunchedEffect(waypoints, map)` — fitting inside `onStyleReady` raced
  the async waypoint load and left the world zoom.
