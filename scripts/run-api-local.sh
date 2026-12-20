#!/usr/bin/env bash
# Local tracker-api on :8081 (MySQL :3307 + Redis :6380 via Colima/docker-compose.local.yml).
set -euo pipefail
REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$REPO_ROOT"

export PATH="/opt/homebrew/bin:${PATH:-}"
if [[ -d /opt/homebrew/opt/openjdk@21/bin ]]; then
  export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@21}"
  export PATH="$JAVA_HOME/bin:$PATH"
fi

MVN="${MVN:-$HOME/.m2/wrapper/dists/apache-maven-3.9.9-bin/33b4b2b4/apache-maven-3.9.9/bin/mvn}"
DOCKER_COMPOSE="${DOCKER_COMPOSE:-docker-compose}"
if command -v docker-compose >/dev/null 2>&1; then
  :
elif docker compose version >/dev/null 2>&1; then
  DOCKER_COMPOSE="docker compose"
else
  echo "Docker not found. Install Colima: brew install colima docker docker-compose && colima start"
  exit 1
fi

if ! docker ps >/dev/null 2>&1; then
  echo "Starting Colima…"
  colima start
fi

echo "Starting MySQL + Redis…"
$DOCKER_COMPOSE -f docker-compose.yml -f docker-compose.local.yml up -d mysql redis

export DATABASE_URL="${DATABASE_URL:-jdbc:mysql://localhost:3307/tc_tracker?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC}"
export DATABASE_USER="${DATABASE_USER:-tc_tracker}"
export DATABASE_PASSWORD="${DATABASE_PASSWORD:-tc_tracker}"
export REDIS_HOST="${REDIS_HOST:-localhost}"
export REDIS_PORT="${REDIS_PORT:-6380}"
export SERVER_PORT="${SERVER_PORT:-8081}"

JAR="$REPO_ROOT/services/tracker-api/target/tracker-api-1.0.0-SNAPSHOT.jar"
if [[ ! -f "$JAR" ]]; then
  echo "Building tracker-api…"
  "$MVN" -pl services/tracker-api -am clean package -DskipTests -q
fi

echo "API → http://localhost:${SERVER_PORT}/api/health"
exec java -jar "$JAR"