# app/ui/auth — AGENTS.md

Authentication and user profile screens ([ADR 0001](../../../../../../../../docs/decisions/0001-backend-supabase.md), T-005).

Browse-first ([ADR 0008](../../../../../../../../docs/decisions/0008-guest-browsing.md)): login/register are regular routes
(`login?returnRoute=...`, `register?returnRoute=...`) in `MainActivity`'s single app graph — there is no
separate auth graph. After successful sign-in the app navigates to `returnRoute`; sign-out returns to the feed.

## Files

- `LoginScreen.kt` — Email + password sign-in form with inline validation and error snackbar.
- `RegisterScreen.kt` — Username + email + password registration form with inline validation and a long snackbar for errors and the "check your e-mail" confirmation notice.
- `ProfileScreen.kt` — User avatar initial badge, username, email, trip/photo counters, and sign-out action.
- `AuthViewModel.kt` — Manages login/register form state, validation (`AuthValidator`), and reactive `sessionState`.
- `ProfileViewModel.kt` — Loads `UserProfile` (`profiles` + `trips` / `mushroom_photos` counts) and triggers sign-out.
