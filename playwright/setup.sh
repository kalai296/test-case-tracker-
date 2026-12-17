#!/usr/bin/env bash
# Install Playwright deps when npm is missing from PATH (common in IDE terminals).
set -euo pipefail
cd "$(dirname "$0")"

nvm_node_version() {
  local v
  v="$(cat .nvmrc 2>/dev/null || echo "24.15.0")"
  v="${v#v}"
  printf '%s' "$v"
}

prepend_nvm_node_bin() {
  local ver bin
  ver="$(nvm_node_version)"
  bin="$HOME/.nvm/versions/node/v${ver}/bin"
  if [[ -x "$bin/npm" ]]; then
    export PATH="$bin:$PATH"
    return 0
  fi
  return 1
}

load_nvm() {
  if command -v npm >/dev/null 2>&1; then
    return 0
  fi
  prepend_nvm_node_bin && return 0

  export NVM_DIR="${NVM_DIR:-$HOME/.nvm}"
  if [[ ! -s "$NVM_DIR/nvm.sh" ]]; then
    return 1
  fi
  # shellcheck source=/dev/null
  set +e
  . "$NVM_DIR/nvm.sh"
  local ver
  ver="$(nvm_node_version)"
  nvm install "$ver"
  nvm use "$ver"
  set -e
  command -v npm >/dev/null 2>&1
}

if ! load_nvm; then
  echo "npm not found."
  echo "  Install Node 18+ via nvm: https://github.com/nvm-sh/nvm"
  echo "  Or run: export PATH=\"\$HOME/.nvm/versions/node/v$(nvm_node_version)/bin:\$PATH\""
  exit 1
fi

echo "Using node $(node -v) at $(command -v node)"

if ! npm install 2>/dev/null; then
  echo "npm install failed (TLS/corporate proxy?). Retrying with strict-ssl disabled for this run…"
  npm_config_strict_ssl=false npm install
fi

npm run install:browsers
echo "Setup complete. Run: npm test   (or: npm run test:api / npm run test:ui)"