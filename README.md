# Toad

Spokojna aplikacja Android dla grzybiarzy i miłośników lasu — w klimacie wyciszenia (*Shinrin-yoku*). Łączy codzienne sceny leśne, mapę lasów i znalezisk, nagrywanie tras GPS, offline'owy atlas grzybów oraz silnik prawdopodobieństwa wysypu oparty o dane pogodowe.

## Screenshots

| Las (Ekran główny) | Wyciszenie w lesie | Atlas Lasu | Mapa leśna |
| :---: | :---: | :---: | :---: |
| ![Las](docs/screenshots/home.png) | ![Wyciszenie w lesie](docs/screenshots/ambience.png) | ![Atlas Lasu](docs/screenshots/atlas.png) | ![Mapa leśna](docs/screenshots/map.png) |

## Vision

Toad łączy spokojny charakter aplikacji mindfulness z praktycznymi narzędziami terenowymi:
- **codzienny las** — ekran główny otwiera się zdjęciem lasu zmieniającym się każdego dnia, z bezpośrednim wejściem w pełnoekranowe filmy z lasu i dźwięki natury,
- **co teraz rośnie** — sezonowe gatunki i wskaźnik warunków grzybowych na podstawie historii opadów i temperatury,
- **mapa i trasy GPS** — ciemnozielona mapa wektorowa (MapLibre + OpenStreetMap), nagrywanie spaceru, lokalizator auta i znaleziska społeczności,
- **atlas grzybów offline** — 25 gatunków ze zdjęciami, kalendarzem sezonowości, ostrzeżeniami o toksyczności i listą podobnych gatunków.

## Features

- **Las (Home)** — codziennie zmieniające się zdjęcie lasu, półprzezroczysta karta warunków grzybowych, karuzela gatunków w sezonie oraz *Wieści ze ściółki* ze zdjęciami społeczności.
- **Wyciszenie w lesie** — 10 pełnoekranowych, pionowych pętli wideo (mgła, deszcz, strumień, wodospad, buczyna, poranek, bór, las po deszczu, ścieżka, zmierzch) oraz 4 offline'owe dźwięki natury (*Las*, *Deszcz*, *Strumień*, *Wodospad*).
- **Atlas Lasu** — katalog 25 gatunków z prawdziwymi zdjęciami offline, wyszukiwarką pełnotekstową (Room FTS4), szybkimi filtrami i sekcją podobnych gatunków.
- **Mapa leśna** — wektorowy styl leśny na kafelkach OpenFreeMap (MapLibre + OSM), klastry znalezisk, heatmapa prawdopodobieństwa i marker zaparkowanego samochodu.
- **Wyprawy GPS** — nagrywanie śladu trasy, dodawanie zdjęć z lokalizacją oraz zapis historii wyjść.
- **Konto** — przeglądanie bez logowania (*browse-first*), logowanie na żądanie przy publikowaniu zdjęć i zapisie tras (Supabase Auth).

## Architecture

Single-module Android app (`app/`) backed by **Supabase** ([ADR 0001](docs/decisions/0001-backend-supabase.md)), **MapLibre + OSM** ([ADR 0002](docs/decisions/0002-maps-maplibre.md)), and **Open-Meteo** ([ADR 0003](docs/decisions/0003-weather-open-meteo.md)):

```
app/src/main/java/com/github/ljarka/toad/
  ToadApp.kt                  Hilt entry point (@HiltAndroidApp)
  MainActivity.kt             Compose host & navigation (@AndroidEntryPoint)
  ui/
    theme/                    Paleta Calm Deep Forest, typografia i komponenty bazowe
    feed/                     Ekran główny: codzienny las, warunki, sezon, feed społeczności
    ambience/                 Pełnoekranowe filmy z lasu + dźwięki natury (Media3 ExoPlayer)
    map/                      Mapa leśna + klastry + heatmapa + marker auta (MapLibre)
    species/                  Atlas Lasu i szczegóły gatunków offline (Room + FTS4)
    trip/                     Nagrywanie trasy GPS i zdjęcia z wyprawy
    auth/                     Logowanie, rejestracja, profil (Supabase Auth)
  data/
    forest/                   Katalog 10 scen leśnych (zdjęcia, filmy, dźwięki offline)
    supabase/                 Klient Supabase (Auth, Postgrest, Storage, Realtime)
    weather/                  Klient Open-Meteo (v1/archive + v1/forecast) i cache
    probability/              Silnik prawdopodobieństwa występowania grzybów (na urządzeniu)
supabase/
  migrations/                 Schemat PostgreSQL/PostGIS, tabele, indeksy GiST i polityki RLS
```

## Supabase setup

1. Utwórz projekt na [supabase.com](https://supabase.com) (darmowy plan).
2. Wgraj schemat bazy danych z [`supabase/migrations/0001_initial_schema.sql`](supabase/migrations/0001_initial_schema.sql) (albo użyj `./scripts/db.sh apply`).
3. Dodaj dane dostępowe projektu do `local.properties` (plik ignorowany przez Git):
   ```properties
   supabase.url=https://twoj-projekt.supabase.co
   supabase.anon_key=eyJ...
   ```

## Quick start

```bash
# Weryfikacja (lint + testy jednostkowe + testy screenshotów Paparazzi + assembleDebug)
./scripts/verify.sh

# Instalacja na podłączonym telefonie / emulatorze
./gradlew :app:installDebug
```

## Documentation

- [AGENTS.md](AGENTS.md) — zasady, mapa modułów, gdzie co jest
- [docs/tasks/](docs/tasks/README.md) — kolejka zadań
- [docs/decisions/](docs/decisions/README.md) — decyzje architektoniczne (ADR)
- [docs/ASSETS-LICENSE.md](docs/ASSETS-LICENSE.md) — źródła i licencje filmów oraz zdjęć grzybów
- [docs/history.md](docs/history.md) — co było robione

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
