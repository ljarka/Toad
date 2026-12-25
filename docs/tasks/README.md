# Toad — Task queue

Tasks in priority order. Take the first `ready` task without an owner request.

## Status legend
- `ready` — fully designed, an agent can implement without further questions
- `draft` — idea captured, design incomplete
- `in-progress` — currently being implemented
- `done` — implemented and verified (commit hash in the task file)
- `blocked` — waiting for external decision or dependency

## Queue

| Task | Description | Status | Phase |
|---|---|---|---|
| [T-001](T-001-supabase-spike.md) | Supabase + Android SDK integration spike | `done` (`94e42af`) | Etap 0 |
| [T-002](T-002-maplibre-spike.md) | MapLibre + GPS track recording spike | `done` | Etap 0 |
| [T-003](T-003-weather-api-spike.md) | Open-Meteo weather API spike | `done` (`974fc85`) | Etap 0 |
| [T-004](T-004-repo-ci-schema.md) | Repo structure, CI, Supabase schema | `done` (`974fc85`) | Etap 1 |
| [T-005](T-005-auth.md) | Auth: login, register, profile | `done` (`71170f2`, `41cbe12`) | Etap 2 |
| [T-006](T-006-species-db.md) | Species database (Room + seed data) | `done` (`d13200a`) | Etap 3 |
| [T-007](T-007-species-guide.md) | Species guide screen | `done` (`72209d9`) | Etap 3 |
| [T-008](T-008-home-feed.md) | Home screen: season info + community feed | `done` (`89eab88`) | Etap 4 |
| [T-009](T-009-photo-upload.md) | Photo upload with GPS + species tag | `done` (`cbcad29`) | Etap 5 |
| [T-010](T-010-community-map.md) | Community photo map | `done` (`3a6e81f`) | Etap 5 |
| [T-011](T-011-probability.md) | Mushroom probability engine | `done` (`8daa784`) | Etap 6 |
| [T-012](T-012-probability-ui.md) | Probability display on home + map | `done` (`8a74702`) | Etap 6 |
| [T-013](T-013-gps-route.md) | Trip: GPS route recording | `done` (`da9924f`, `92d76c6`) | Etap 7 |
| [T-014](T-014-car-marker.md) | Trip: car location marker | `done` (`6211d4c`) | Etap 7 |
| [T-015](T-015-trip-photos.md) | Trip: attach photos to route | `done` (`3535f7b`) | Etap 7 |
| [T-016](T-016-trip-history.md) | Trip history list + detail | `done` (`1033494`) | Etap 7 |
| [T-017](T-017-trip-planning.md) | Trip planning UX (pre-trip route sketch) | `done` (`cf9e11f`) | Etap 7 |
| [T-018](T-018-release.md) | Release: signing + Obtainium | `done` (`00baedd`, `v0.1.0`) | Etap 8 |
| [T-019](T-019-location-privacy.md) | Hide exact find locations and private photo files | `in-progress` (`0011` to be applied by owner) | — |

**No `ready` task.** All planned stages (Etap 0–8) are done. The owner picks the next direction;
candidate ideas, not yet specified: offline map tiles for the forest (no signal), "good mushroom day"
notifications from the probability engine, a larger species catalog.

## Roadmap

| Etap | Description | Done |
|---|---|---|
| Etap 0 — Tech spikes | Supabase, MapLibre, weather API | 3/3 |
| Etap 1 — Foundation | Repo structure, CI, Supabase schema | 1/1 |
| Etap 2 — Auth | Login, register, profile | 1/1 |
| Etap 3 — Species | Catalog, species guide screen | 2/2 |
| Etap 4 — Home feed | Season info, community photos | 1/1 |
| Etap 5 — Photo sharing | Upload + GPS, community map | 2/2 |
| Etap 6 — Probability | Algorithm + display | 2/2 |
| Etap 7 — Trip | Route, car, photos, history, planning | 5/5 |
| Etap 8 — Release | Signing, distribution | 1/1 |
