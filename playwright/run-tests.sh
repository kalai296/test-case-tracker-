#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

ver="$(cat .nvmrc 2>/dev/null || echo "24.15.0")"
ver="${ver#v}"
bin="$HOME/.nvm/versions/node/v${ver}/bin"
if [[ -x "$bin/npm" ]]; then
  export PATH="$bin:$PATH"
elif [[ -s "${NVM_DIR:-$HOME/.nvm}/nvm.sh" ]]; then
  # shellcheck source=/dev/null
  . "${NVM_DIR:-$HOME/.nvm}/nvm.sh"
  nvm use "$ver" >/dev/null 2>&1 || true
fi

if [[ ! -d node_modules ]]; then
  ./setup.sh
fi

exec npm test "$@"