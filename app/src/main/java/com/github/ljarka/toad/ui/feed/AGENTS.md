# app/ui/feed — AGENTS.md

Home feed screen (T-008): mushrooms in season + community photo feed.
Probability display on home screen (T-012): gauge card between season section and feed.

## Files

- `FeedScreen.kt` — main composable; uses `PullToRefreshBox`, infinite scroll, realtime prepend. Top bar shows "Zaloguj się" for guests (`isAuthenticated`/`onSignIn` params) or the profile icon for signed-in users (ADR-0008).
- `FeedViewModel.kt` — `FeedState` + pagination (`loadMore`) + pull-to-refresh + realtime via `SupabaseClient.channel`; loads probability via `ProbabilityRepository` for Warsaw (52.2, 21.0) on init.
- `SeasonCard.kt` — `SeasonSection` header with current-month species in a `LazyRow`.
- `FeedPhotoCard.kt` — community photo card: avatar initial, Supabase Storage photo, species tag, relative time, and delete action for its owner.
- `ProbabilityCard.kt` — probability card with `ProbabilityGauge`, label, score, and expandable `FactorBreakdownTable`. Shows loading state when `ProbabilityResult` is null.
- `ProbabilityGauge.kt` — animated arc gauge (Canvas, `animateFloatAsState`); score 0–100; color driven by caller.
- `HomeScreen.kt` — legacy placeholder kept for `HomeScreenScreenshotTest`; not used in navigation.

## Notes

- `FeedScreen` is wired into `MainActivity`'s `AppNavGraph` at route `"home"`.
- Photos load from the public `mushroom-photos` Supabase Storage path; the 🍄 emoji remains the fallback when loading fails.
- Authenticated users can delete only their own feed photos; deletion removes the original, thumbnail, and database row after confirmation.
- Realtime subscription silently fails if Supabase URL is a placeholder; feed still shows data from HTTP.
- Probability uses a fixed default location (Warsaw) until a location service is added.
