#!/usr/bin/env bash
set -euo pipefail
REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$REPO_ROOT"

if [[ -d /opt/homebrew/opt/openjdk@21/bin ]]; then
  export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@21}"
  export PATH="$JAVA_HOME/bin:$PATH"
fi

MVN="${MVN:-mvn}"
export CPX_SERVER_PORT="${CPX_SERVER_PORT:-8082}"

JAR="$REPO_ROOT/services/cpx-api/target/cpx-api-1.0.0-SNAPSHOT.jar"
if [[ ! -f "$JAR" ]]; then
  echo "Building cpx-api…"
  "$MVN" -pl services/cpx-api -am package -DskipTests -q
fi

echo "CPX API → http://localhost:${CPX_SERVER_PORT}/clinical-patient-experience/v1/health"
exec java -jar "$JAR"