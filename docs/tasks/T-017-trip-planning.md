# T-017 — Trip planning (pre-trip route sketch)

**Status:** done (`cf9e11f`)  
**Phase:** Etap 7  

## Goal

Before going to the forest, the user can draw a planned route on the map, add waypoints, and save it.
During the trip the planned route is shown as a dashed overlay alongside the GPS-recorded track.
After the trip, the detail screens show how closely the walk followed the plan.

## Decisions (owner, 2026-12-12)

1. **Drawing UX: sequential taps.** Each tap on the map appends a numbered waypoint; waypoints can be
   dragged to reposition. No freehand drawing (fat-finger noise, harder to store/edit).
2. **Plans are private.** `planned_trips` RLS = owner only; no sharing in this task (can be added later
   with an `is_public` column, like `trips`).
3. **No live deviation warnings.** During recording the plan is only a dashed overlay. After the trip:
   "Zgodność z planem X%" = share of recorded track points lying within **100 m** of the planned
   polyline (point-to-segment distance).

## Scope

- Migration `0009_planned_trips.sql`: table `planned_trips` (id, user_id, title, route
  `geography(LineString,4326)`, created_at), owner-only RLS, grants; `trips.planned_trip_id`
  (FK, `on delete set null`). Added to `scripts/db.sh apply`.
- `data/trip/PlannedTripRepository` — list / create / delete own plans, fetch one by id.
- `TripRouteUtils`: decode EWKB hex LineStrings (PostgREST returns geography as hex EWKB — also fixes
  the T-016 history route, which was parsed as EWKT and came back empty), `planCompliancePercent`.
- `ui/trip/TripPlanScreen` (route `tripPlan`, login-gated): tap to add, drag to move, "Cofnij",
  "Wyczyść", distance, "Zapisz plan" with optional title. Entry: "Zaplanuj" pill on the map and
  "Nowy plan" on the trip start screen. A saved plan becomes the selected plan.
- Trip start screen (IDLE): pick a saved plan (or none), delete a plan.
- Recording screen: selected plan as dashed blue line under the track.
- Post-trip detail (`tripDetail/{tripId}?planId=`) and history detail: plan overlay + compliance stat;
  `saveTrip` stores `planned_trip_id`.

## Acceptance

- [x] Plan with ≥2 points can be drawn, edited by drag, saved, listed, deleted.
- [x] Selected plan visible as dashed line while recording.
- [x] Saved trip remembers its plan; detail + history show overlay and "Zgodność z planem X%".
- [x] History detail shows the saved route (EWKB fix).
- [x] Unit tests: EWKB decode, compliance; `./scripts/verify.sh` green.
