# app/data/forest — AGENTS.md

Predefined daily forest scenes, bundled vertical looping forest videos, and offline ambient nature audio catalog.

## Files

- `DailyForestCatalog.kt` — `ForestScene` (10 predefined forest scenes with `@DrawableRes imageRes` + `@RawRes videoRes`), `ForestSound` (4 offline Ogg/Opus loops in `res/raw/`), deterministic daily selector `sceneForDate(LocalDate)`, and `sceneById(id)`. Credits in `docs/ASSETS-LICENSE.md`.
