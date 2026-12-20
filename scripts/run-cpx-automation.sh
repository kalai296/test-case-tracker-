#!/usr/bin/env bash
# Run CPX API (Playwright + Rest Assured), optional UI and perf.
set -euo pipefail
REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$REPO_ROOT"

export PATH="/opt/homebrew/bin:${PATH:-}"
if [[ -d /opt/homebrew/opt/openjdk@21/bin ]]; then
  export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@21}"
  export PATH="$JAVA_HOME/bin:$PATH"
fi
MVN="${MVN:-mvn}"

RUN_UI="${RUN_UI:-0}"
RUN_PERF="${RUN_PERF:-0}"
CPX_API_BASE_URL="${CPX_API_BASE_URL:-http://localhost:8082}"

cpx_up() {
  curl -sf "${CPX_API_BASE_URL}/clinical-patient-experience/v1/health" >/dev/null 2>&1
}

if ! cpx_up; then
  echo "Starting CPX API…"
  "$REPO_ROOT/scripts/start-cpx-api.sh" &
  for _ in $(seq 1 45); do
    cpx_up && break
    sleep 1
  done
fi
if ! cpx_up; then
  echo "CPX API not reachable at ${CPX_API_BASE_URL}"
  exit 1
fi

echo "=== Rest Assured (embedded Spring Boot) ==="
"$MVN" -pl services/cpx-api test -q

echo "=== Playwright CPX API ==="
source "$REPO_ROOT/playwright/env.sh"
ensure_node
(cd "$REPO_ROOT/playwright" && CPX_API_BASE_URL="$CPX_API_BASE_URL" PLAYWRIGHT_SKIP_WEBSERVER=1 npm run test:cpx)

if [[ "$RUN_UI" == "1" ]]; then
  echo "=== Playwright CPX UI ==="
  (cd "$REPO_ROOT/playwright" && CPX_API_BASE_URL="$CPX_API_BASE_URL" PLAYWRIGHT_SKIP_WEBSERVER=1 npm run test:cpx:ui)
fi

if [[ "$RUN_PERF" == "1" ]]; then
  echo "=== k6 ==="
  (cd "$REPO_ROOT/playwright" && CPX_API_BASE_URL="$CPX_API_BASE_URL" npm run test:perf:cpx)
  echo "=== Gatling ==="
  "$REPO_ROOT/scripts/run-gatling-cpx.sh"
fi

echo "CPX automation finished OK."