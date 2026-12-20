---
name: cpx-automation
description: Hub for CPX test automation — Playwright, Rest Assured, k6, Gatling. Use when writing, running, or extending CPX acceptance and performance tests.
---

# CPX automation (knowledge hub)

Spec **CPX-2026-001** acceptance criteria must be provable in CI. This repo uses **four automation channels** for different strengths:

| Channel | Path | Best for |
|---------|------|----------|
| **Playwright API** | `playwright/tests/api/cpx/` | Fast TS specs, same stack as UI, `@CPX` tags |
| **Rest Assured** | `services/cpx-api/src/test/java/.../api/` | Java-native contract tests beside the service, Hamcrest |
| **Playwright UI** | `playwright/tests/ui/cpx-*.spec.ts` | Patient/staff journeys, `data-testid` |
| **k6** | `playwright/perf/k6/` | Lightweight perf smoke, threshold gates |
| **Gatling** | `performance/gatling-cpx/` | Heavier load, HTML reports, SLA assertions |

## Child skills (read these for depth)

- **[cpx-api-automation](../cpx-api-automation/SKILL.md)** — Playwright + Rest Assured patterns, fixtures, traceability
- **[cpx-performance-automation](../cpx-performance-automation/SKILL.md)** — k6 + Gatling, NFR-01, when to use which

## Traceability rule

Every automated test names the **user story** in the test title or Javadoc:

- `US-01`, `US-02`, … from the spec
- Tags: `@CPX` + `@P0` (JUnit) or `@CPX @P0` (Playwright describe)

## One command suite (local)

```bash
./scripts/run-cpx-automation.sh
```

## When adding a new acceptance criterion

1. Implement API behavior in `CheckInService`.
2. Add **Rest Assured** test (canonical for Java reviewers).
3. Mirror **Playwright API** test if TS suite must stay in sync for release gate.
4. Add UI test only if the AC is user-visible.
5. Update perf only if path is hot or NFR changes.
6. Update traceability in `docs/specs/CPX-2026-001-pre-visit-checkin.md`.