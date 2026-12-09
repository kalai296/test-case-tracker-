# Test Case Tracker — distributed architecture

Standalone product (separate from `consumerapps-test`). Replaces file-only storage with **PostgreSQL** and adds horizontal scale patterns.

## Request path

```mermaid
flowchart LR
  UI[React frontend]
  LB[Nginx load balancer]
  GW1[API Gateway 1]
  GW2[API Gateway 2]
  API1[Tracker API 1]
  API2[Tracker API 2]
  PG[(PostgreSQL)]
  RD[(Redis)]

  UI --> LB
  LB --> GW1 & GW2
  GW1 --> API1
  GW2 --> API2
  API1 & API2 --> PG
  API1 & API2 --> RD
  GW1 & GW2 --> RD
```

| Component | Role |
|-----------|------|
| **Frontend** | SPA (Vite + React); calls public API URL only |
| **Load balancer** | Nginx `least_conn` across gateway replicas |
| **API Gateway** | Spring Cloud Gateway; routing, CORS, **Redis token-bucket rate limit** |
| **Tracker API** | Spring Boot 3; JPA + Flyway; **Redis cache** for merged tracker reads |
| **PostgreSQL** | Durable workbooks, manual / automated / mapping rows |
| **Redis** | Distributed rate limiting + shared response cache |

## Data model

- `workbook` — logical `.xlsx` name
- `manual_tc`, `automated_test`, `mapping_row` — same semantics as the Python tracker sheets

Excel import/export and full parity with the legacy UI are **follow-up** work; this repo proves the platform shape.

## Local run

```bash
docker compose up --build
```

- UI: http://localhost:5173  
- API (via LB): http://localhost:8090/api/health  

## Production notes

- Point gateways at a **single tracker-api service** behind k8s Service, or keep per-pod URIs with a shared DB.
- Use managed Postgres + Redis (ElastiCache / Memorystore).
- Terminate TLS at cloud LB; pass `X-Forwarded-For` for rate-limit keys.
- Add auth (OAuth / API keys) at the gateway before exposing beyond VPN.

## Relation to consumerapps Python tool

The Python app in `consumerapps-test/tools/test-case-tracker/` remains a lightweight local editor. This repo is the **team-hosted, HA** product direction.