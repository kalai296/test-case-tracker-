#!/usr/bin/env bash
# Verify Docker CLI is available before docker compose.
if command -v docker >/dev/null 2>&1; then
  if docker info >/dev/null 2>&1; then
    echo "Docker is running."
    exit 0
  fi
  echo "Docker is installed but the daemon is not running."
  echo "  Open Docker Desktop from Applications and wait until it shows 'running'."
  exit 1
fi

if [[ -x "/Applications/Docker.app/Contents/Resources/bin/docker" ]]; then
  echo "Docker Desktop is installed but 'docker' is not on PATH."
  echo "  Open Docker Desktop once, or add:"
  echo '  export PATH="/Applications/Docker.app/Contents/Resources/bin:$PATH"'
  exit 1
fi

echo "Docker is not installed."
echo "  macOS: install Docker Desktop — https://docs.docker.com/desktop/setup/install/mac-install/"
echo "  Or:    brew install --cask docker"
echo ""
echo "Without Docker you can still run Playwright if the API/UI are already up;"
echo "  set API_BASE_URL / UI_BASE_URL in playwright/.env (see playwright/README.md)."
exit 1