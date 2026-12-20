
# Local Development Runbook

## Requirements

- Java 25
- Maven 3.9+
- Docker (required for Testcontainers integration tests and local infra)
- Node.js 24+
- npm
- OpenAI API key (save per user in **AI Settings**, or optional platform fallback via `OPENAI_API_KEY`)

## Quick Start

**Portfolio / full demo (recommended):** one Docker command — UI, gateway, all microservices, Kafka, LocalStack S3, Camunda 8.10, observability:

```bash
make up
# open http://localhost:5173 — demo / demo
```

`make up` creates `.env` from `.env.example` if missing. Compose also supplies dev defaults when `.env` is absent.

**Local JVM development** (services on host, infra in Docker):

```bash
make infra-up
make backend-verify
cd frontend/web-app && npm ci && npm run dev
```

Optional: `cp .env.example .env` to customize secrets for JVM runs.

## Environment

```bash
export JWT_SECRET=change-me-change-me-change-me-change-me
export CAREERFLOW_INTERNAL_API_KEY=local-internal-key
export CAREERFLOW_EMAIL_ENCRYPTION_KEY=0123456789abcdef0123456789abcdef
export CAREERFLOW_AI_ENCRYPTION_KEY=0123456789abcdef0123456789abcdef
export CAREERFLOW_ADMIN_PASSWORD=ChangeMeNow123!
# Optional platform fallback when users have not saved their own key:
# export OPENAI_API_KEY=your_openai_api_key_here
```

`CAREERFLOW_EMAIL_ENCRYPTION_KEY` and `CAREERFLOW_AI_ENCRYPTION_KEY` must be exactly 32 characters (encrypt stored credentials).

Each user saves their OpenAI API key in the app under **Settings → AI Settings** (`/settings/ai`). Keys are encrypted at rest in `careerflow_ai` PostgreSQL.

## Infrastructure Ports

Host Postgres ports apply to **`make infra-up`** (`docker-compose.yml`) and local JVM dev. The full Docker stack (`make up` / `compose.yaml`) keeps databases on the internal network only so ports **5432–5439** are not bound on the host.

| Service | Port |
|---------|------|
| profile-postgres | 5432 |
| job-postgres | 5433 |
| matching-postgres | 5434 |
| document-postgres | 5435 |
| workflow-postgres | 5436 |
| auth-postgres | 5437 |
| email-postgres | 5438 |
| ai-generation-postgres | 5439 |
| Kafka | 9092 |
| LocalStack (S3) | 4566 |
| Camunda gateway | 26500 |
| Camunda REST | 8088 |
| Prometheus | 9090 |
| Grafana | 3001 |

## Start Services (local JVM)

Recommended order:

1. auth-service (8079) — requires auth-postgres
2. profile-service (8081)
3. job-service (8082)
4. matching-service (8083)
5. document-service (8085)
6. ai-generation-service (8084) — requires ai-generation-postgres
7. workflow-service (8086)
8. email-service (8087) — requires email-postgres and document-service (for reply attachments)
9. api-gateway-service (8080)
10. frontend (5173)

See also: [Email integration](../email/email-integration.md), [Dashboard & UI](../frontend/dashboard.md).

## Testing

```bash
make backend-verify          # unit + integration + JaCoCo
make frontend-test           # Vitest
cd frontend/web-app && npm run test:e2e   # Playwright (optional)
make docker-build            # verify Dockerfiles
```

Integration tests (Failsafe, `mvn verify`):

- `auth-service`: `AuthFlowIT` (Postgres)
- `document-service`: `DocumentPipelineSmokeIT` (Postgres + LocalStack S3)

Details: [docs/testing/coverage.md](../testing/coverage.md).

## Health Checks

```bash
curl http://localhost:8079/actuator/health
curl http://localhost:8080/actuator/health
curl http://localhost:8081/actuator/health
curl http://localhost:8082/actuator/health
curl http://localhost:8084/actuator/health
curl http://localhost:8085/actuator/health
curl http://localhost:8086/actuator/health
curl http://localhost:8087/actuator/health
```

## Login

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"demo","password":"demo"}' | jq -r '.accessToken')
```

Refresh token:

```bash
curl -X POST http://localhost:8080/api/v1/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refreshToken":"YOUR_REFRESH_TOKEN"}'
```

## WebSocket Workflow Status

Connect with JWT (owner must match workflow):

```text
ws://localhost:8080/ws/workflows/status?processInstanceKey=123&token=ACCESS_TOKEN
```

## Troubleshooting

### `Bind for 0.0.0.0:5437 failed: port is already allocated`

Another stack is using the DB ports (often a previous `make infra-up` or half-finished `make up`). Stop everything and retry:

```bash
make up-fresh
```

Or manually: `make down && make infra-down`, then `make up`.

### CORS error

Check gateway CORS config and ensure OPTIONS is permitted.

### Kafka messages not consumed

```bash
docker exec -it careerflow-kafka /opt/kafka/bin/kafka-topics.sh \
  --bootstrap-server localhost:9092 \
  --list
```

### Document object missing in S3

Ensure `careerflow-localstack` is healthy (`curl -sf http://localhost:4566/_localstack/health`). Bucket `careerflow-documents` is created on first write by document-service.

### AI generation fails

1. Log in and open **AI Settings** (`/settings/ai`) to save a valid OpenAI API key.
2. Optional dev fallback: set `OPENAI_API_KEY` in `.env` (used only when the user has no saved key).
3. Ensure `ai-generation-postgres` is running (port `5439`).

### OpenAI key not picked up (legacy fallback)

```bash
OPENAI_API_KEY=$OPENAI_API_KEY mvn spring-boot:run
```

### Email sync fails

- Set `CAREERFLOW_EMAIL_ENCRYPTION_KEY` (32 chars) in `.env`
- For Gmail, use an app password and enable IMAP
- See [docs/email/email-integration.md](../email/email-integration.md)

### Correlation ID tracing

Pass `X-Correlation-Id` header through the gateway; it is forwarded to downstream services and returned in the response.
