#!/usr/bin/env bash
# Started by Playwright webServer for UI tests (see playwright.config.ts).
set -euo pipefail
cd "$(dirname "$0")"
# shellcheck source=env.sh
source "./env.sh"
ensure_node

set -a
[[ -f .env ]] && source ./.env
set +a

API_BASE_URL="${API_BASE_URL:-http://localhost:8090}"
UI_BASE_URL="${UI_BASE_URL:-http://localhost:5173}"
export API_BASE_URL
REPO_ROOT="$(cd .. && pwd)"
FRONTEND="${REPO_ROOT}/frontend"

CPX_API_BASE_URL="${CPX_API_BASE_URL:-http://localhost:8082}"
export CPX_API_BASE_URL

api_ok() {
  curl -sf "${API_BASE_URL}/api/health" >/dev/null 2>&1
}

cpx_ok() {
  curl -sf "${CPX_API_BASE_URL}/clinical-patient-experience/v1/health" >/dev/null 2>&1
}

ui_ok() {
  curl -sf -o /dev/null "${UI_BASE_URL}/" 2>/dev/null
}

if ! api_ok; then
  if command -v docker >/dev/null 2>&1; then
    echo "[playwright] API down — starting docker compose…"
    (cd "$REPO_ROOT" && docker compose up -d)
    for _ in $(seq 1 90); do
      api_ok && break
      sleep 2
    done
  fi
fi

if ! api_ok; then
  echo ""
  echo "[playwright] API is not reachable at ${API_BASE_URL}/api/health"
  echo "  From repo root, start the stack:  docker compose up --build"
  echo "  Or point API_BASE_URL in playwright/.env to a running API."
  exit 1
fi

if ! cpx_ok; then
  echo "[playwright] CPX API down — starting cpx-api on ${CPX_API_BASE_URL}…"
  bash "$REPO_ROOT/scripts/start-cpx-api.sh" &
  for _ in $(seq 1 45); do
    cpx_ok && break
    sleep 1
  done
fi

if ! cpx_ok; then
  echo "[playwright] CPX API not reachable at ${CPX_API_BASE_URL}/clinical-patient-experience/v1/health"
  echo "  Run:  ./scripts/start-cpx-api.sh"
  exit 1
fi

if ui_ok; then
  echo "[playwright] UI already up at ${UI_BASE_URL}"
  exec sleep infinity
fi

echo "[playwright] Starting Vite dev server (frontend) → ${UI_BASE_URL}"
cd "$FRONTEND"
if [[ ! -d node_modules ]]; then
  npm install
fi
export VITE_API_BASE="$API_BASE_URL"
exec npm run dev -- --host 127.0.0.1 --strictPort --port 5173