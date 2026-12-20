---
name: cpx-performance-automation
description: Performance test automation for CPX using k6 and Gatling — readiness load, thresholds, reports, when to use which tool.
---

# CPX performance automation skill

Maps to spec **NFR-01** (patient-facing p95 latency). This repo implements **two tools** on purpose: different teams and CI stages use different runners.

## k6

**Location:** `playwright/perf/k6/cpx-readiness.js`

| Skill | How it helps |
|--------|----------------|
| Scriptable thresholds | `http_req_duration: ['p(95)<500']` gates merges |
| `setup()` hook | One synthetic appointment + session per run |
| Constant-VUs scenario | Quick smoke on developer laptops |

**Requires:** CPX API already running (`./scripts/start-cpx-api.sh`).

```bash
cd playwright
CPX_API_BASE_URL=http://localhost:8082 npm run test:perf:cpx
```

**When to use k6:** PR smoke, nightly cron, minimal deps (`brew install k6`).

## Gatling

**Location:** `performance/gatling-cpx/`

| Skill | How it helps |
|--------|----------------|
| Java API simulations | Same language as `cpx-api`, versionable beside Maven |
| Injection profiles | `rampUsers`, `constantUsersPerSec` for realistic load |
| Built-in assertions | `global().responseTime().percentile3().lt(500)` |
| HTML reports | `target/gatling/*` for sharing with ops |

**Simulation:** `CpxReadinessSimulation.java` — each virtual user creates an appointment + session, then hammers readiness GET.

```bash
./scripts/run-gatling-cpx.sh
# or
mvn -pl performance/gatling-cpx gatling:test \
  -DcpxBaseUrl=http://localhost:8082
```

**When to use Gatling:** Release candidate, capacity planning, comparing builds with HTML diff.

## Comparison

| | k6 | Gatling |
|--|----|---------|
| Runtime | Go binary | JVM (Maven) |
| Report | CLI + optional cloud | Rich HTML |
| Typical duration | 30s smoke | 20s–minutes |
| CI cost | Low | Medium |

## Prerequisites checklist

1. `cpx.test-endpoints-enabled=true` on target API (for setup traffic).
2. Stable seed data not required — tests create own appointments.
3. Do not point perf at production.

## Extending perf coverage

Add scenarios only for **documented NFRs** or proven hot paths:

1. Duplicate simulation / k6 script with new scenario name.
2. Document threshold in `docs/specs/CPX-2026-001-pre-visit-checkin.md`.
3. Wire into `scripts/run-cpx-automation.sh` optional stage `PERF=1`.