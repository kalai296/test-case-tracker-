#!/usr/bin/env bash
# Start Test Case Tracker API for local dev / Playwright.
# Full stack (recommended): Docker → API on :8090, tracker on :8081 behind gateway.
set -euo pipefail
REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$REPO_ROOT"

find_docker() {
  for c in docker "/Applications/Docker.app/Contents/Resources/bin/docker" "$HOME/.orbstack/bin/docker"; do
    if command -v "$c" >/dev/null 2>&1 || [[ -x "$c" ]]; then
      command -v "$c" >/dev/null 2>&1 && echo "$c" && return 0
      echo "$c" && return 0
    fi
  done
  return 1
}

find_mvn() {
  for m in mvn \
    "$HOME/.m2/wrapper/dists/apache-maven-3.9.9-bin/33b4b2b4/apache-maven-3.9.9/bin/mvn" \
    "/Applications/IntelliJ IDEA.app/Contents/plugins/maven-plugin/lib/maven3/bin/mvn"; do
    if [[ -x "$m" ]]; then
      echo "$m"
      return 0
    fi
  done
  return 1
}

wait_health() {
  local url="$1" tries="${2:-60}"
  for ((i = 1; i <= tries; i++)); do
    if curl -sf "$url" >/dev/null; then
      echo "API healthy: $url"
      return 0
    fi
    sleep 2
  done
  return 1
}

DOCKER="$(find_docker || true)"
MODE="${1:-}"

if [[ -n "$DOCKER" ]] && [[ "$MODE" != "maven" ]]; then
  echo "Using Docker: $DOCKER"
  if ! "$DOCKER" info >/dev/null 2>&1; then
    echo "Docker is installed but not running. Open Docker Desktop, wait until it is ready, then re-run:"
    echo "  $0"
    exit 1
  fi
  COMPOSE_FILES=(-f docker-compose.yml)
  [[ -f docker-compose.local.yml ]] && COMPOSE_FILES+=(-f docker-compose.local.yml)
  if "$DOCKER" compose version >/dev/null 2>&1; then
    "$DOCKER" compose "${COMPOSE_FILES[@]}" up -d --build mysql redis tracker-api-1 gateway-1 load-balancer
  else
    docker-compose "${COMPOSE_FILES[@]}" up -d --build mysql redis tracker-api-1 gateway-1 load-balancer
  fi
  echo "Waiting for API via load balancer (:8090)…"
  wait_health "http://localhost:8090/api/health" 90 || {
    echo "Stack started but health check failed. Logs: docker compose logs -f tracker-api-1"
    exit 1
  }
  echo "Tracker API (via gateway): http://localhost:8090/api/health"
  echo "Optional UI: docker compose up -d frontend  →  http://localhost:5173"
  exit 0
fi

echo "Docker not available — Maven local mode (tracker-api only on :8081)."
MVN="$(find_mvn)" || {
  echo "Maven not found. Install Docker Desktop (recommended) or Apache Maven."
  exit 1
}

JAVA_VER="$("$JAVA_HOME/bin/java" -version 2>&1 | head -1 || java -version 2>&1 | head -1)"
if ! java -version 2>&1 | grep -qE 'version \"(21|22|23|24)'; then
  echo "This project needs JDK 21+. Current: $JAVA_VER"
  echo "Install Amazon Corretto 21: https://docs.aws.amazon.com/corretto/latest/corretto-21-ug/downloads-list.html"
  echo "Then: export JAVA_HOME=\$(/usr/libexec/java_home -v 21)"
  exit 1
fi

if ! nc -z localhost 3307 2>/dev/null && ! nc -z localhost 3306 2>/dev/null; then
  echo "MySQL is not running on :3306 or :3307."
  echo "With Docker: start Docker Desktop, then run:  $0"
  echo "Or run only DB: docker compose up -d mysql redis"
  exit 1
fi

export DATABASE_URL="${DATABASE_URL:-jdbc:mysql://localhost:3307/tc_tracker?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC}"
export DATABASE_USER="${DATABASE_USER:-tc_tracker}"
export DATABASE_PASSWORD="${DATABASE_PASSWORD:-tc_tracker}"
export REDIS_HOST="${REDIS_HOST:-localhost}"
export REDIS_PORT="${REDIS_PORT:-6380}"
export SERVER_PORT="${SERVER_PORT:-8081}"

if ! nc -z "$REDIS_HOST" "$REDIS_PORT" 2>/dev/null; then
  echo "Redis not reachable at ${REDIS_HOST}:${REDIS_PORT} (set REDIS_HOST/REDIS_PORT or start redis)."
  exit 1
fi

echo "Starting tracker-api on http://localhost:${SERVER_PORT} …"
echo "For Playwright, set API_BASE_URL=http://localhost:${SERVER_PORT} in playwright/.env (no gateway)."
exec "$MVN" -pl services/tracker-api -am spring-boot:run