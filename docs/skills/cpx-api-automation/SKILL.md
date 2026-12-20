---
name: cpx-api-automation
description: API test automation for CPX using Playwright (TypeScript) and Rest Assured (Java). Fixtures, tags, spec mapping, and CI commands.
---

# CPX API automation skill

## Goals

- Prove **acceptance criteria** without PHI in test data
- Keep **parallel implementations** (Playwright + Rest Assured) aligned on the same US IDs
- Prefer **synthetic appointments** (`POST /test/appointments`) over shared demo IDs

## Playwright API automation

**Location:** `playwright/tests/api/cpx/`

| File | Purpose |
|------|---------|
| `helpers.ts` | `createTestAppointment`, `createSession`, `verifySession`, `completeAllTasks` |
| `health.spec.ts` | Service metadata / `specId` |
| `check-in.spec.ts` | US-01, US-02, US-03, readiness READY |

**Config:** `playwright.config.ts` → project `cpx-api`, `baseURL` = `CPX_API_BASE_URL` (default `http://localhost:8082`), `workers: 1` (H2 file DB).

**Tags:** Put `@CPX @P0` in `test.describe` title; filter with `-g "@CPX"`.

**Skills used:**

| Skill | Application |
|--------|-------------|
| HTTP client fluency | Playwright `request` fixture, JSON asserts |
| Test data design | Unique `apt-*` per test via test endpoint |
| Negative testing | 400 on ineligible visit type, OTP lockout |
| API-first UI tests | UI specs import helpers from `../api/cpx/helpers` |

**Commands:**

```bash
cd playwright
CPX_API_BASE_URL=http://localhost:8082 npm run test:cpx
```

## Rest Assured automation

**Location:** `services/cpx-api/src/test/java/com/healthcare/cpx/api/`

| File | Purpose |
|------|---------|
| `CpxRestAssuredSupport.java` | Base URI, paths, demo OTP/DOB, JSON helpers |
| `CpxHealthRestAssuredIT.java` | Health contract |
| `CheckInRestAssuredIT.java` | Same US coverage as Playwright `check-in.spec.ts` |

**Pattern:** `@SpringBootTest(webEnvironment = RANDOM_PORT)` — full HTTP stack, in-memory H2 (`src/test/resources/application.yml`).

**Skills used:**

| Skill | Application |
|--------|-------------|
| Rest Assured DSL | `given().when().then()`, JSON path |
| Hamcrest matchers | `equalTo`, `hasItems`, `containsString` for payloads |
| JUnit 5 tags | `@Tag("CPX")`, `@Tag("P0")` for selective runs |
| Spring Boot integration | No separate server process in CI |

**Commands:**

```bash
mvn -pl services/cpx-api test -Dtest='*RestAssuredIT'
# or all tests including context load:
mvn -pl services/cpx-api test
```

## Keeping Playwright and Rest Assured in sync

When you change behavior:

1. Update **Rest Assured** first (next to production code).
2. Copy scenario list to **Playwright** `check-in.spec.ts` (titles should match).
3. Run `./scripts/run-cpx-automation.sh`.

## Fixture contract (both stacks)

| Step | Method |
|------|--------|
| Create appointment | `POST .../test/appointments` body `{ patientId, patientDob, visitType }` |
| Start check-in | `POST .../appointments/{id}/check-in-sessions` |
| Verify | `POST .../check-in-sessions/{id}/verify` `{ dateOfBirth, otp }` |
| Task | `PATCH .../tasks/{taskId}` `{ payload: "<json string>" }` |
| Readiness | `GET .../appointments/{id}/readiness` |

Demo OTP: `123456`, DOB: `1990-01-15`.

## Anti-patterns

- Do not use production patient IDs in tests.
- Do not run CPX Playwright API tests with `fullyParallel` against file H2.
- Do not assert PHI in SMS bodies (not applicable in this demo API).