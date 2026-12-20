# CPX-2026-001 — Pre-visit digital check-in

| Field | Value |
|--------|--------|
| Status | Implemented (demo) |
| Service | `services/cpx-api` |
| UI | `/cpx` in `frontend` |

## Traceability

| Spec ID | Code / tests |
|---------|----------------|
| FR-01 | `CheckInService.createSession`, `check-in.spec.ts` US-01 |
| FR-02 / US-02 | OTP lockout, `check-in.spec.ts` |
| FR-05 / US-03 | `PATIENT_REPORTED` on medications task |
| FR-08 | `audit_event` table + `AuditEventRepository` |
| Staff readiness | `GET .../readiness`, `cpx-staff.spec.ts` |
| NFR-01 (p95) | `playwright/perf/k6/cpx-readiness.js`, `performance/gatling-cpx` |
| API automation (Java) | `services/cpx-api/.../api/*RestAssuredIT.java` |
| Automation skills | `docs/skills/cpx-automation/`, `cpx-api-automation/`, `cpx-performance-automation/` |

## Run locally

```bash
./scripts/start-cpx-api.sh          # :8082
cd frontend && npm install && npm run dev   # :5173, proxies CPX
```

## Automation

```bash
./scripts/run-cpx-automation.sh              # Rest Assured + Playwright API
RUN_UI=1 ./scripts/run-cpx-automation.sh     # + Playwright UI
RUN_PERF=1 ./scripts/run-cpx-automation.sh   # + k6 + Gatling (CPX API must be up; k6 on PATH)
mvn -pl services/cpx-api test -Dtest='*RestAssuredIT'
cd playwright && npm run test:cpx:all && npm run test:perf:cpx
./scripts/run-gatling-cpx.sh
```