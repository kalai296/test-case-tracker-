# Test Case Tracker (product)

Distributed **Test Case Tracker**: Java Spring Boot API, React frontend, MySQL, Redis cache, API Gateway with rate limiting, and nginx load balancing.

**Not** part of `consumerapps-test` — separate repository and deployment lifecycle.

## Quick start

```bash
docker compose up --build
```

| URL | Service |
|-----|---------|
| http://localhost:5173 | Frontend |
| http://localhost:8090/api/health | API via load balancer → gateway → tracker-api |

## Modules

| Path | Description |
|------|-------------|
| `services/tracker-api` | Spring Boot REST API, Flyway, JPA, Redis cache |
| `gateway` | Spring Cloud Gateway + Redis rate limiter |
| `frontend` | React SPA |
| `deploy/nginx` | Load balancer config |
| `docs/ARCHITECTURE.md` | System design |

## Develop backend only

```bash
# MySQL on :3307, Redis on :6380 (or docker compose up mysql redis)
export DATABASE_URL=jdbc:mysql://localhost:3307/tc_tracker?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
export DATABASE_USER=tc_tracker DATABASE_PASSWORD=tc_tracker
export REDIS_HOST=localhost REDIS_PORT=6380
mvn -pl services/tracker-api spring-boot:run
```

Gateway:

```bash
export TRACKER_API_URI=http://localhost:8081 REDIS_HOST=localhost REDIS_PORT=6380
mvn -pl gateway spring-boot:run
```

## Frontend dev

```bash
cd frontend && npm install && VITE_API_BASE=http://localhost:8090 npm run dev
```

## Playwright (UI + API automation)

```bash
# Start stack (repo root; requires Docker Desktop):
docker compose up --build

cd playwright && ./setup.sh && npm test
```

If `npm` or `docker` is not found, see [playwright/README.md](playwright/README.md).

See [playwright/README.md](playwright/README.md).

## API (initial)

- `GET /api/health`
- `GET /api/meta`
- `GET /api/tracker/merged`
- `POST /api/manual` — create manual row in a workbook

## License

Internal Swiggy QA tooling — adjust as per org policy.