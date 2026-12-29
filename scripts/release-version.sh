#!/usr/bin/env bash
# Used by .github/workflows/release.yml. Reads VERSION and prints step outputs:
#   tag=vX.Y.Z
#   publish=true|false   (false when that release already exists)
# Needs GH_TOKEN, GITHUB_REPOSITORY and GITHUB_SHA.
set -euo pipefail
cd "$(dirname "$0")/.."

fail() { echo "::error::$1" >&2; exit 1; }

version=$(cat VERSION)
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || fail "VERSION must be X.Y.Z, got '$version'."
tag="v$version"

# Listing (instead of fetching one release) keeps "not found" apart from an API failure.
# Drafts are only returned when GH_TOKEN has contents: write; if visible, fail early instead of
# ignoring a draft and colliding later in `gh release create`.
releases=$(gh api --paginate "repos/$GITHUB_REPOSITORY/releases?per_page=100" \
  --jq '.[] | "\(if .draft then "draft" else "published" end)\t\(.tag_name // "")"')
if grep -qxF $'published\t'"$tag" <<< "$releases"; then
  echo "::notice::$tag is already released, nothing to do." >&2
  printf 'tag=%s\npublish=false\n' "$tag"
  exit 0
fi
if grep -qxF $'draft\t'"$tag" <<< "$releases"; then
  fail "Draft release for $tag already exists. Delete or publish it, or raise VERSION."
fi

# Exact ref first, then the commit behind an annotated tag (^{}), which wins when present.
tagged=$(git ls-remote origin "refs/tags/$tag" "refs/tags/$tag^{}" | tail -n 1 | cut -f 1)
if [ -n "$tagged" ] && [ "$tagged" != "$GITHUB_SHA" ]; then
  fail "Tag $tag points to $tagged but has no release. Delete the tag or raise VERSION."
fi

printf 'tag=%s\npublish=true\n' "$tag"
