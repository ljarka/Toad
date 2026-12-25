# 0010 — Release by merging a change of the VERSION file

Status: Accepted · Date: 2026-12-25 · Supersedes the release trigger in [0007](0007-ci-distribution.md)

## Decision

`VERSION` in the repo root holds the version as `X.Y.Z`. When a change to it lands on `main`,
`release.yml` builds the signed APK and then creates the tag `vX.Y.Z` and the GitHub release in one
step. Pushing a tag no longer starts a release.

## Why

Agents working in the cloud can merge PRs but cannot push tags (HTTP 403), so every release needed
the owner's Mac.

## Consequences

- Building and tagging happen in one workflow, because a tag created with `GITHUB_TOKEN` does not
  start other workflows.
- The tag is created last: a failed build leaves nothing to clean up. Merge the fix, then run the
  workflow by hand (`workflow_dispatch`, `main` only).
- An already released version is skipped. A tag without a release on another commit is an error.
- Merging a `VERSION` change publishes to every phone using Obtainium, so it needs the owner's consent.
- `versionCode` is still `run_number * 10`; renaming `release.yml` would reset it and break updates.
