# Playwright automation (UI + API)

End-to-end checks against the **Test Case Tracker** stack using [@playwright/test](https://playwright.dev/docs/intro).

| Project | What it exercises | Default base URL |
|---------|-------------------|------------------|
| `api` | REST via `request` fixture (no browser) | `http://localhost:8090` |
| `ui` | React SPA in Chromium | `http://localhost:5173` |

## Prerequisites

- **Node.js 18+** (you have nvm; IDE terminals often skip `~/.zshrc`, so use `./setup.sh` below)
- **Docker Desktop** (optional if API/UI already run elsewhere) — start the stack from **repo root**, not `playwright/`:

```bash
cd /path/to/test-case-tracker    # parent of playwright/
./scripts/check-docker.sh        # from repo root; or: docker compose version
docker compose up --build
```

If `docker: command not found`, install [Docker Desktop for Mac](https://docs.docker.com/desktop/setup/install/mac-install/) and open the app before `docker compose`.

## Setup

You are already in `playwright/` when you see that path in your prompt — do **not** `cd playwright` again.

```bash
cd /path/to/test-case-tracker/playwright
cp .env.example .env             # optional — defaults match docker compose
chmod +x setup.sh run-tests.sh
./setup.sh                       # loads nvm, npm install, Chromium
```

If `npm: command not found` in Cursor’s terminal:

```bash
export NVM_DIR="$HOME/.nvm" && . "$NVM_DIR/nvm.sh" && nvm use
# or permanently use the repo script:
./setup.sh
```

## Run tests

**UI tests** auto-start the frontend via `start-ui.sh` (Playwright `webServer`). The **API must be up** first (default `http://localhost:8090`):

```bash
# From repo root (Docker required for full stack):
docker compose up --build
```

If the API is already running elsewhere, set `API_BASE_URL` in `playwright/.env`. If both servers are already running, set `PLAYWRIGHT_SKIP_WEBSERVER=1`.

```bash
npm test              # api + ui (UI runs **headed** by default)
# If `npm` / `npx` is not on PATH (common in Cursor terminal):
./pw.sh test
./pw.sh test --project=api
./pw.sh test tests/ui/demo-flow.spec.ts --project=ui
./debug-demo.sh       # demo spec in Playwright Inspector (--debug)
./run-tests.sh        # npm test via nvm

npm run test:api      # API only (when npm works)
npm run test:ui       # UI in visible Chromium
npm run test:demo     # manager demo flow
npm run test:demo:debug
npm run test:ui:headless
npm run report        # open last HTML report
```

## Environment

| Variable | Default | Description |
|----------|---------|-------------|
| `API_BASE_URL` | `http://localhost:8090` | Load balancer → gateway |
| `UI_BASE_URL` | `http://localhost:5173` | Frontend |

Set `CI=true` to enable retries and stricter `forbidOnly`.

## Layout

```
playwright/
  playwright.config.ts   # projects: api, ui
  tests/
    api/                 # HTTP API specs
    ui/                  # browser specs
```

Add new specs under `tests/api` or `tests/ui`; file names must end with `.spec.ts`.