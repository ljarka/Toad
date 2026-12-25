# app/ui/feed — AGENTS.md

Calm Forest Sanctuary home feed: daily forest hero image + frosted probability card + seasonal species + community photo feed.

## Files

- `FeedScreen.kt` — main composable on `ToadColors.ForestCanvas`; edge-to-edge `DailyForestHero` (rotates daily across 10 predefined scenes from `DailyForestCatalog`) with top-left profile circle, serif "Toad" wordmark, and top-right button opening `ForestAmbienceScreen`. Includes `PullToRefreshBox`, infinite scroll, realtime prepend, time-of-day greeting, and soft-white circular add-photo FAB.
- `FeedViewModel.kt` — `FeedState` + pagination (`loadMore`) + pull-to-refresh + realtime via `SupabaseClient.channel`; loads probability via `ProbabilityRepository` for Warsaw (52.2, 21.0) on init.
- `SeasonCard.kt` — borderless Calm-style `SeasonSection` `LazyRow` with forest-backed mushroom tiles and quiet edibility/habitat metadata.
- `FeedPhotoCard.kt` — rounded `20.dp` community photo card without dividers: avatar initial, Supabase Storage photo, species dot + label, relative time, and delete action for its owner.
- `ProbabilityCard.kt` — frosted `ForestGlassCard` nestled into the lower fade of the daily forest hero, with circular `ProbabilityGauge` and expandable `FactorBreakdownTable`.
- `ProbabilityGauge.kt` — minimal 360° circular ring gauge (Canvas, `animateFloatAsState`).
- `HomeScreen.kt` — legacy placeholder kept for `HomeScreenScreenshotTest`; not used in navigation.

## Notes

- `FeedScreen` is wired into `MainActivity`'s `AppNavGraph` at route `"home"`.
- Photos load from the private `mushroom-photos` bucket via `photoImageRequest` (ADR-0009); the feed never requests `location`; the 🍄 emoji remains the fallback when loading fails.
- Authenticated users can delete only their own feed photos; deletion removes the original, thumbnail, and database row after confirmation.
- Realtime subscription silently fails if Supabase URL is a placeholder; feed still shows data from HTTP.
- Probability uses a fixed default location (Warsaw) until a location service is added.
