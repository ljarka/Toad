# app/ui/species — AGENTS.md

Calm Forest "Atlas Lasu" species guide: browsable, searchable mushroom catalog.

## Files

- `SpeciesListScreen.kt` — Bottom nav "Atlas" tab on `ToadColors.ForestCanvas`. Large serif "Atlas Lasu" header, frosted search pill (FTS, debounce 300 ms), single Calm-style horizontal pill filter strip (`Wszystkie`, `Jadalne`, `W sezonie`, `Iglaste`, `Liściaste`, `Trujące`), and borderless 2-column `LazyVerticalGrid` with real Wikimedia Commons mushroom photos (`speciesImageRes`) and quiet dot+season metadata. Also provides shared `edibilityLabel`, `edibilityColor`, `EdibilityBadge`, `habitatLabel`, and `SeasonBar`.
- `SpeciesImages.kt` — maps all 25 catalog species IDs to bundled offline `R.drawable.species_01..25` WebP photographs (credits in `docs/ASSETS-LICENSE.md`).
- `SpeciesDetailScreen.kt` — Full species detail on `ToadColors.ForestCanvas`: edge-to-edge hero photograph fading into the canvas with floating back `ForestIconCircle`, warning banners for deadly/toxic species, season bar, habitat pills, description, and lookalikes `ForestGlassCard` list with thumbnails.
- `SpeciesViewModel.kt` — Hilt ViewModel: combines FTS search results with season/edibility/habitat filters via `combine()`. Pre-selects current month as season filter. `loadSpeciesDetail(id)` loads entity + lookalike entities.

## Navigation

Routes wired in `MainActivity.AppNavGraph`:
- `speciesList` → bottom nav tab
- `speciesDetail/{speciesId}` → navigated from list card or photo upload

## Edibility badge colors
`edible`=green (#2E7D32), `inedible`=gray (#757575), `toxic`=orange (#E65100), `deadly`=red (#C62828).

## Lookalikes
Stored as comma-separated species IDs in `SpeciesEntity.lookalikes`. Borowik szlachetny (id=1) → id=9 (Muchomor sromotnikowy).
