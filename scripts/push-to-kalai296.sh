#!/usr/bin/env bash
# Push tracked branches to https://github.com/kalai296/test-case-tracker-
# Prereq: empty repo created on GitHub as kalai296, and git auth as kalai296 (see scripts/README-kalai296.md).
set -euo pipefail
cd "$(dirname "$0")/.."

REMOTE="${1:-kalai296}"
if ! git remote get-url "$REMOTE" >/dev/null 2>&1; then
  echo "Missing remote '$REMOTE'. Run:"
  echo "  git remote add kalai296 https://github.com/kalai296/test-case-tracker-.git"
  exit 1
fi

for br in switch-to-mysql main; do
  if git show-ref --verify --quiet "refs/heads/$br"; then
    echo "Pushing $br → $REMOTE..."
    git push -u "$REMOTE" "$br"
  fi
done

echo "Done: https://github.com/kalai296/test-case-tracker-"