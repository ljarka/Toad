# Toad

A calm Android app for mushroom hunters and forest lovers, in the quiet spirit of *Shinrin-yoku* (forest bathing). It brings together daily forest scenes, a map of forests and finds, GPS route recording, an offline mushroom atlas, and an engine that estimates the chance of mushrooms from weather data.

## Screenshots

| Forest (Home) | Quiet time in the forest | Forest Atlas | Forest map |
| :---: | :---: | :---: | :---: |
| ![Forest](docs/screenshots/home.png) | ![Quiet time in the forest](docs/screenshots/ambience.png) | ![Forest Atlas](docs/screenshots/atlas.png) | ![Forest map](docs/screenshots/map.png) |

## Vision

Toad combines the calm of a mindfulness app with practical tools for the field:
- **a forest for every day** — the home screen opens with a forest photo that changes daily and leads straight to full-screen forest videos and nature sounds,
- **what is growing now** — species in season and an indicator of mushroom conditions based on past rainfall and temperature,
- **map and GPS routes** — a dark green vector map (MapLibre + OpenStreetMap), walk recording, a car locator and finds from the community,
- **offline mushroom atlas** — 25 species with photos, a season calendar, toxicity warnings and a list of similar species.

## Features

- **Forest (Home, *Las*)** — a forest photo that changes daily, a translucent card with mushroom conditions, a carousel of species in season, and *Wieści ze ściółki* ("News from the forest floor") with photos from the community.
- **Quiet time in the forest (*Wyciszenie w lesie*)** — 10 full-screen vertical video loops (mist, rain, stream, waterfall, beech wood, morning, pine forest, forest after rain, path, dusk) and 4 offline nature sounds (forest, rain, stream, waterfall).
- **Forest Atlas (*Atlas Lasu*)** — a catalog of 25 species with real photos available offline, full-text search (Room FTS4), quick filters and a section on similar species.
- **Forest map (*Mapa leśna*)** — a vector forest style on OpenFreeMap tiles (MapLibre + OSM), clusters of finds, a probability heatmap and a marker for the parked car.
- **GPS trips (*Wyprawy*)** — route recording, photos with location, and a history of past trips.
- **Account (*Konto*)** — browse first, without logging in; login is requested only when publishing photos or saving routes (Supabase Auth).

## Architecture

Single-module Android app (`app/`) backed by **Supabase** ([ADR 0001](docs/decisions/0001-backend-supabase.md)), **MapLibre + OSM** ([ADR 0002](docs/decisions/0002-maps-maplibre.md)), and **Open-Meteo** ([ADR 0003](docs/decisions/0003-weather-open-meteo.md)):

```
app/src/main/java/com/github/ljarka/toad/
  ToadApp.kt                  Hilt entry point (@HiltAndroidApp)
  MainActivity.kt             Compose host & navigation (@AndroidEntryPoint)
  ui/
    theme/                    Calm Deep Forest palette, typography and base components
    feed/                     Home: daily forest, conditions, season, community feed
    ambience/                 Full-screen forest videos + nature sounds (Media3 ExoPlayer)
    map/                      Forest map + clusters + heatmap + car marker (MapLibre)
    species/                  Forest Atlas and species details, offline (Room + FTS4)
    trip/                     GPS route recording and trip photos
    auth/                     Login, registration, profile (Supabase Auth)
  data/
    forest/                   Catalog of 10 forest scenes (photos, videos, offline sounds)
    supabase/                 Supabase client (Auth, Postgrest, Storage, Realtime)
    weather/                  Open-Meteo client (v1/archive + v1/forecast) and cache
    probability/              Mushroom probability engine (on the device)
supabase/
  migrations/                 PostgreSQL/PostGIS schema, tables, GiST indexes and RLS policies
```

## Supabase setup

1. Create a project at [supabase.com](https://supabase.com) (free plan).
2. Load the database schema from [`supabase/migrations/0001_initial_schema.sql`](supabase/migrations/0001_initial_schema.sql) (or use `./scripts/db.sh apply`).
3. Add the project credentials to `local.properties` (ignored by Git):
   ```properties
   supabase.url=https://your-project.supabase.co
   supabase.anon_key=eyJ...
   ```

## Quick start

```bash
# Verification (lint + unit tests + Paparazzi screenshot tests + assembleDebug)
./scripts/verify.sh

# Install on a connected phone or emulator
./gradlew :app:installDebug
```

## Documentation

- [AGENTS.md](AGENTS.md) — rules, module map, where things are
- [docs/tasks/](docs/tasks/README.md) — task queue
- [docs/decisions/](docs/decisions/README.md) — architecture decisions (ADRs)
- [docs/ASSETS-LICENSE.md](docs/ASSETS-LICENSE.md) — sources and licenses of the videos and mushroom photos
- [docs/history.md](docs/history.md) — what was done when

## Releasing (Obtainium)

Change the number in [VERSION](VERSION) (e.g. `0.10.0`) and merge it to `main`. The [release workflow](.github/workflows/release.yml) builds a signed APK, then creates the tag and the GitHub release. Do not push tags or create releases by hand.

If the build failed, merge the fix and run the workflow again: Actions → Release → Run workflow. A version that is already released is skipped.

One-time setup: create a signing key and store it as repository secrets. **Keep the keystore and passwords safe**: updates must be signed with the same key.

```bash
keytool -genkeypair -keystore ~/toad-release.jks -alias toad -keyalg RSA -keysize 4096 -validity 10000
gh secret set TOAD_KEYSTORE_BASE64 < <(base64 -i ~/toad-release.jks)
gh secret set TOAD_KEYSTORE_PASSWORD
gh secret set TOAD_KEY_ALIAS --body toad
gh secret set TOAD_KEY_PASSWORD
```

In Obtainium: Add app -> `https://github.com/ljarka/Toad`.
