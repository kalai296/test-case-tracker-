---
name: cpx-spec-development
description: Build and test Clinical Patient Experience (CPX) from spec CPX-2026-001 — Java microservice, React UI, Playwright API/UI, k6 performance. Use when implementing or extending pre-visit check-in.
---

# CPX spec-based development skill

## When to use

- Adding FR/US items to CPX-2026-001
- Wiring automation to new acceptance criteria
- Onboarding dev or QA to this repo’s CPX slice

## Repository map

| Layer | Path | Skill applied |
|--------|------|----------------|
| Spec | `docs/specs/CPX-2026-001-pre-visit-checkin.md` | Traceability IDs |
| API | `services/cpx-api` | Spring Boot, JPA, Flyway, problem+json |
| UI | `frontend/src/cpx` | React, react-router, `data-testid` hooks |
| Automation hub | `docs/skills/cpx-automation/SKILL.md` | Playwright, Rest Assured, k6, Gatling |
| API tests (TS) | `playwright/tests/api/cpx` | `@CPX @P0`, helpers |
| API tests (Java) | `services/cpx-api/.../api/*RestAssuredIT` | Rest Assured + JUnit tags |
| UI tests | `playwright/tests/ui/cpx-*.spec.ts` | Patient + staff flows |
| Perf k6 | `playwright/perf/k6/cpx-readiness.js` | p95 threshold |
| Perf Gatling | `performance/gatling-cpx` | Load + HTML report |

## Development workflow (spec → code)

1. **Locate the FR/US** in the spec chat or `docs/specs/`.
2. **API first**: add behavior in `CheckInService`, expose in `CheckInController`, audit if PHI-related.
3. **Tag traceability** in commit message: `CPX FR-0x` / `US-0x`.
4. **Automate AC**: extend `check-in.spec.ts` or UI spec; use `helpers.ts` for session bootstrap.
5. **UI**: patient flows need `data-testid="cpx-*"` for stable selectors.
6. **DoD**: `./scripts/run-cpx-automation.sh` green (Rest Assured + Playwright API).

## Skills → how they help

### Domain

| Skill | Helps you |
|--------|-----------|
| Clinical registration flow | Correct session states (`INVITED` → `IN_PROGRESS` → `READY` / `LOCKED`) |
| HIPAA minimum necessary | Staff queue shows readiness flags, not raw insurance payloads |
| Patient-reported meds | `source: PATIENT_REPORTED` in med task JSON (FR-05) |

### Backend

| Skill | Helps you |
|--------|-----------|
| REST + validation | `VerifyRequest`, consistent 400/404 via `CpxExceptionHandler` |
| JPA + Flyway | Schema versioning for regulated audit tables |
| Transaction boundaries | `@Transactional` on session/task updates |
| Test-only endpoints | `TestDataController` gated by `cpx.test-endpoints-enabled` |

### Frontend

| Skill | Helps you |
|--------|-----------|
| Accessible forms | Labels on DOB/OTP; `role="alert"` on errors |
| Vite proxy | `/clinical-patient-experience` → `:8082` in dev |
| Route isolation | `/cpx/*` without breaking tracker at `/` |

### Automation

| Skill | Helps you |
|--------|-----------|
| Requirement tags | `@CPX @P0` in describe blocks for CI filtering |
| API fixtures | `createTestAppointment` avoids shared seed collisions |
| UI + API blend | UI test seeds session via API, asserts readiness via API |
| k6 thresholds | Encode NFR p95 in `options.thresholds` |

### Agent / Cursor skills (optional)

| Skill | Use for CPX |
|--------|-------------|
| `review-security` | OTP lockout, test endpoints, IDOR on `sessionId` |
| `review-bugbot` | Regressions on readiness logic |
| `split-to-prs` | Separate API vs UI vs perf changes |

## Commands

```bash
./scripts/start-cpx-api.sh
cd playwright && npm run test:cpx && npm run test:cpx:ui
k6 run playwright/perf/k6/cpx-readiness.js
```

## Adding a new user story

1. Add Gherkin block to spec doc.
2. Implement in `CheckInService`.
3. Add one API test per AC line; add UI test only for user-visible AC.
4. Update traceability table in spec doc.