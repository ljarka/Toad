# T-019 — Hide exact find locations and private photo files

**Status:** in-progress (code ready, `0011` not applied to production)  
**ADR:** [0009](../decisions/0009-location-and-photo-privacy.md)

## Scope

- Migration `0011_private_locations_and_files.sql`: `photo_locations`, blur trigger + backfill, RPCs,
  private bucket + storage read policy. Added to `scripts/db.sh apply`.
- App: authenticated image loading (`ui/photo/PhotoImages.kt`), feed no longer requests `location`,
  privacy notes on the upload screen and the map pin sheet.

## Rollout (owner)

1. Merge, release (`VERSION`, [ADR 0010](../decisions/0010-release-from-version-file.md)), update the app on every phone.
2. `./scripts/db.sh apply`.
3. Check: a guest sees feed photos; `select count(*) from photo_locations` equals the photo count.

## Acceptance

- [x] Guest and other users get only blurred points; owner gets exact ones (local Postgres + PostGIS).
- [x] Guest cannot read files of private photos, also via a forged row pointing at them (local Postgres).
- [ ] Checked on the production project after `0011`.
