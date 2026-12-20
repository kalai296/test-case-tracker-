#!/usr/bin/env bash
# Demo test in Playwright Inspector (step-through debug).
set -euo pipefail
cd "$(dirname "$0")"
exec ./pw.sh test tests/ui/demo-flow.spec.ts --project=ui --debug "$@"