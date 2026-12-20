#!/usr/bin/env bash
# Run Playwright CLI without npx (fixes "command not found: npx" in Cursor terminal).
set -euo pipefail
cd "$(dirname "$0")"
# shellcheck source=env.sh
source "./env.sh"

if ! ensure_node; then
  echo "Node/npm not found. Run: ./setup.sh"
  exit 1
fi

if [[ ! -x node_modules/.bin/playwright ]]; then
  echo "Playwright not installed. Run: ./setup.sh"
  exit 1
fi

exec ./node_modules/.bin/playwright "$@"