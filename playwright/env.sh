# shellcheck shell=bash
# Source from playwright/*.sh — puts Node/npm on PATH in IDE terminals.

nvm_node_version() {
  local v
  v="$(cat .nvmrc 2>/dev/null || echo "24.15.0")"
  v="${v#v}"
  printf '%s' "$v"
}

ensure_node() {
  if command -v npm >/dev/null 2>&1; then
    return 0
  fi
  local ver bin
  ver="$(nvm_node_version)"
  bin="$HOME/.nvm/versions/node/v${ver}/bin"
  if [[ -x "$bin/npm" ]]; then
    export PATH="$bin:$PATH"
    return 0
  fi
  export NVM_DIR="${NVM_DIR:-$HOME/.nvm}"
  if [[ -s "$NVM_DIR/nvm.sh" ]]; then
    # shellcheck source=/dev/null
    set +e
    . "$NVM_DIR/nvm.sh"
    nvm install "$ver"
    nvm use "$ver"
    set -e
  fi
  command -v npm >/dev/null 2>&1
}