# GitHub Actions CI (kalai296)

Workflow: [`.github/workflows/ci.yml`](../.github/workflows/ci.yml)

## When it runs

| Event | Branches |
|--------|-----------|
| **Pull request** | `main`, `switch-to-mysql` |
| **Push** (including after PR merge) | `main`, `switch-to-mysql` |

## Jobs

1. **Maven** — `services/tracker-api` and `services/cpx-api` tests (includes Rest Assured ITs).
2. **CPX Playwright** — CPX API JAR on in-memory H2, then Playwright API + CPX UI specs.

Performance (k6 / Gatling) is not in default CI; run locally with `RUN_PERF=1 ./scripts/run-cpx-automation.sh`.

## Enable on GitHub

1. Push this workflow to [kalai296/test-case-tracker-](https://github.com/kalai296/test-case-tracker-).
2. Repo → **Settings** → **Actions** → General → allow Actions.
3. Open a PR or merge to `switch-to-mysql` / `main`; check the **Actions** tab.

## Local parity

```bash
./scripts/run-cpx-automation.sh
RUN_UI=1 ./scripts/run-cpx-automation.sh
mvn -pl services/tracker-api,services/cpx-api test
```