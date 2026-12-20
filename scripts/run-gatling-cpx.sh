#!/usr/bin/env bash
set -euo pipefail
REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
export PATH="/opt/homebrew/bin:${PATH:-}"
if [[ -d /opt/homebrew/opt/openjdk@21/bin ]]; then
  export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@21}"
  export PATH="$JAVA_HOME/bin:$PATH"
fi
CPX_API_BASE_URL="${CPX_API_BASE_URL:-http://localhost:8082}"
export CPX_API_BASE_URL
MVN="${MVN:-mvn}"

echo "Gatling → ${CPX_API_BASE_URL} (report under performance/gatling-cpx/target/gatling)"
cd "$REPO_ROOT"
"$MVN" -pl performance/gatling-cpx -am gatling:test -DcpxBaseUrl="$CPX_API_BASE_URL"