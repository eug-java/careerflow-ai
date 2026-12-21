# CareerFlow AI

AI-powered resume tailoring and job application automation platform built with Java microservices, Camunda 8 workflows, Kafka event streaming, Spring AI, and React.

---

![CI](https://github.com/eug-java/careerflow-ai/actions/workflows/ci.yml/badge.svg)

---

# Overview

CareerFlow AI helps candidates automatically generate tailored resumes and cover letters for specific job descriptions using AI-powered workflows.

The platform demonstrates a production-style distributed architecture using:

Main capabilities:

- Create and manage candidate profiles
- Create and manage job descriptions manually
- Parse raw job descriptions with AI
- Generate tailored resumes and cover letters
- Orchestrate document generation with Camunda 8
- Publish document events through Kafka
- Store generated documents in LocalStack S3
- Preview documents in the UI
- Download documents as PDF or DOCX
- Track workflow status with WebSocket and polling fallback
- Protect APIs with JWT authentication
- **Dashboard** with KPIs, top matches, activity feed, and smart next actions
- **Email integration** — sync recruiter inbox (IMAP), classify offers/rejections/vacancies, reply with resume/cover letter PDFs (SMTP)

## Tech Stack

### Backend

- Java 25
- Spring Boot 4.2.1
- Spring Cloud Gateway
- Spring Security
- Spring AI
- Camunda 8.10
- Kafka
- PostgreSQL
- LocalStack S3
- Micrometer / Prometheus ready
- Maven

### Frontend

- React
- TypeScript
- Vite
- Tailwind CSS
- Axios
- React Router

---

# Architecture

```text

React Frontend
      |
      v
Reactive API Gateway
      |
      +-----------------------------+
      |                             |
      v                             v
Auth Service                 Profile Service
Job Service                  Matching Service
AI Generation Service        Workflow Service
Document Service
Email Service
      |
      v
Kafka
      |
      v
Document Service
      |
      +------------+
      |            |
      v            v
PostgreSQL       LocalStack S3

```
# Main Workflow

```text
User creates profile
User creates or AI-parses job description
User selects profile and job
User starts document generation
Workflow Service starts Camunda process
AI Generation Service creates content
Workflow Service publishes Kafka event
Document Service stores document metadata in PostgreSQL
Document Service stores document content in LocalStack S3
Frontend shows status and document preview
User downloads PDF or DOCX
```

# Services

| Service | Port | Description |
|---|---|---|
|api-gateway-service	|8080|	Single API entry point|
|auth-service	|8079|	Login and JWT issuing|
|profile-service	|8081|	Candidate profiles|
|job-service	|8082|	Job descriptions|
|matching-service	|8083|	Job/profile matching|
|ai-generation-service	|8084|	AI generation and parsing|
|document-service	|8085|	Documents, LocalStack S3, PDF/DOCX export|
|workflow-service	|8086|	Camunda workflow orchestration|
|email-service	|8087|	IMAP/SMTP recruiter email integration|
|Kafka	|9092|	Event streaming|
|LocalStack S3	|4566|	S3-compatible document storage|
|Camunda	|8088|	Engine REST API (host mapping)|
|Prometheus	|9090|	Metrics|
|Grafana	|3001|	Dashboards|



# Running the Project
## Requirements
- Java 25
- Maven 3.9+
- Docker
- Node.js 24+

## Quick start (portfolio / reviewers)

One command — full stack (Postgres ×8, Kafka, LocalStack S3, Camunda 8.10, 9 backend services, frontend, Prometheus, Grafana, Jaeger):

```bash
make up
# first run: image build can take several minutes
# workflow-service can take about a minute after containers start while Camunda becomes ready and BPMN deploys
# if a host port is already in use (e.g. 5437): make up-fresh
```

| URL | What |
|-----|------|
| http://localhost:5173 | UI — login **demo** / **demo** |
| http://localhost:8080 | API gateway |
| http://localhost:8080/swagger-ui.html | Aggregated API docs |

**Works out of the box:** profiles, jobs, matching, application tracker, Camunda workflows, document pipeline (Kafka → document-service → LocalStack S3), PDF/DOCX export, dashboard — using **template fallback** when no OpenAI key is configured. `ai-generation-service` starts without `OPENAI_API_KEY`.

Local demo notes:

- Compose sets `CAMUNDA_SECURITY_AUTHORIZATIONS_ENABLED=false` because Camunda 8.10 enables authorizations by default and the local unprotected client has no granted permissions.
- LocalStack Community keeps S3 objects only for the lifetime of that container. After `make down` and a new `make up`, PostgreSQL still has document metadata, but missing object content returns **404**. Generate the document again.

**Optional (not required for demo):**

- **Real AI text:** add your key in the UI (**AI Settings**) or set `OPENAI_API_KEY` in `.env` before `make up`.
- **Email inbox:** connect a real mailbox in the UI (IMAP/SMTP).
- **GitHub login:** set `GITHUB_*` and `VITE_GITHUB_OAUTH_CLIENT_ID` in `.env` and rebuild frontend.

Copy `.env.example` → `.env` only if you want to customize secrets; defaults are embedded in `compose.yaml` for local Docker.

## Start Infrastructure (local JVM dev)

```bash
make infra-up
# or
docker compose -f docker-compose.yml up -d
```

Infrastructure includes PostgreSQL (profile `:5432`, job `:5433`, matching `:5434`, document `:5435`, workflow `:5436`, auth `:5437`, email `:5438`, ai `:5439`), Kafka, LocalStack S3, Camunda 8.10, Prometheus, and Grafana.

### Full stack in Docker (one command)

Same as [Quick start (portfolio / reviewers)](#quick-start-portfolio--reviewers): `make up` or `docker compose up -d --build` (no `.env` required for local demo defaults).

This builds and starts all 9 backend services, frontend, Postgres, Kafka, LocalStack S3, Camunda 8.10, Prometheus, and Grafana.

| URL | Service |
|-----|---------|
| http://localhost:5173 | Frontend |
| http://localhost:8080 | API Gateway |
| http://localhost:4566 | LocalStack (S3 API for documents) |
| http://localhost:3001 | Grafana (admin/admin) |
| http://localhost:9090 | Prometheus |
| http://localhost:16686 | Jaeger UI (distributed tracing) |

Demo login: `demo` / `demo`

Infrastructure only (for local JVM development):

```bash
make infra-up
# or: docker compose -f docker-compose.yml up -d
```

## Start Backend Services (local JVM)

```bash
make backend-verify   # build + unit/integration tests first
```

Run each service from its module (auth-service needs `auth-postgres` on port `5437`):

```bash
cd backend/auth-service && mvn spring-boot:run
```

Recommended order: auth → profile → job → matching → document → ai-generation → workflow → email → api-gateway.

## Start Frontend

```bash
cd frontend/web-app
npm ci
npm run dev
```

Frontend:

[http://localhost:5173](http://localhost:5173)

Demo login:

```text
demo / demo
```

## Test Coverage

Backend uses [JaCoCo](https://www.jacoco.org/) during `mvn verify`. Each module must maintain at least **95% line coverage** (excluding Spring Boot application entrypoints). Current unit-test measurement is **100% line and branch coverage** on that same scope. Module-level details, exclusions, and test counts: [docs/testing/coverage.md](docs/testing/coverage.md).

```bash
make backend-verify
```

Integration tests use **Testcontainers** (Failsafe):

- `DocumentPipelineSmokeIT` in `document-service` (PostgreSQL + LocalStack S3)
- `AuthFlowIT` in `auth-service` (register → login → refresh rotation → logout)

Frontend unit tests use **Vitest** (4 test files; no coverage gate in CI):

```bash
make frontend-test
```

Playwright E2E:

```bash
cd frontend/web-app && npm run test:e2e          # UI-only specs
cd frontend/web-app && npm run test:e2e:fullstack # auth flow against real API (needs compose.e2e.yaml)
```

Full-stack auth E2E locally:

```bash
docker compose -f compose.e2e.yaml up -d --build
# wait for http://localhost:8080/actuator/health
cd frontend/web-app
VITE_API_BASE_URL=http://localhost:8080 npm run test:e2e:fullstack
```

CI runs UI E2E on every push and full-stack auth E2E with `compose.e2e.yaml`.

HTML coverage reports: `backend/<module>/target/site/jacoco/index.html`.

CI runs backend verify, frontend lint/test/build, Playwright E2E (UI + full-stack auth), Docker image builds, compose validation, and dependency review on PRs.

## Developer Commands (Makefile)

| Command | Description |
|---------|-------------|
| `make up` | Build and start full stack |
| `make down` | Stop full stack |
| `make infra-up` | Start infrastructure containers |
| `make backend-verify` | Backend tests + JaCoCo (stop the full stack first; gateway tests use host port 8080) |
| `make frontend-test` | Frontend Vitest suite |
| `make frontend-build` | Lint + production build |
| `make docker-build` | Build core Docker images |
| `make compose-validate` | Validate compose files |

## Kubernetes

Starter manifests for auth-service, api-gateway, and frontend live in [`deploy/kubernetes/`](deploy/kubernetes/README.md). Build images, fill secrets, and apply the YAML files for a minimal cluster deployment.

## Observability

All HTTP requests propagate `X-Correlation-Id` through the API gateway and microservices (MDC logging in servlet services).

OpenTelemetry traces export to Jaeger when `TRACING_SAMPLING_PROBABILITY` is above zero (enabled in full `compose.yaml` stack). UI: http://localhost:16686

Prometheus scrapes `/actuator/prometheus` on each service using Docker Compose **service names** as hostnames (e.g. `auth-service:8079`).

## Environment Configuration

Set environment variables (see `.env.example`):

```Bash
export JWT_SECRET=change-me-change-me-change-me-change-me
export CAREERFLOW_INTERNAL_API_KEY=local-internal-key
export CAREERFLOW_EMAIL_ENCRYPTION_KEY=0123456789abcdef0123456789abcdef
export CAREERFLOW_AI_ENCRYPTION_KEY=0123456789abcdef0123456789abcdef
export CAREERFLOW_ADMIN_PASSWORD=ChangeMeNow123!
# Optional platform fallback OpenAI key:
# export OPENAI_API_KEY=your_key_here
```

`CAREERFLOW_EMAIL_ENCRYPTION_KEY` and `CAREERFLOW_AI_ENCRYPTION_KEY` must be exactly 32 characters — used to encrypt mailbox passwords and per-user OpenAI keys.

Each user configures their OpenAI API key in the UI at **AI Settings** (`/settings/ai`). The key is stored encrypted in PostgreSQL (`careerflow_ai` on port `5439`).

`JWT_SECRET` must be at least 32 characters and shared across auth-service, api-gateway, and all resource servers.

`CAREERFLOW_INTERNAL_API_KEY` secures service-to-service calls (workflow → ai-generation → profile/job).

Refresh tokens are stored in PostgreSQL (`careerflow_auth` on port `5437`), not in memory.

WebSocket workflow status requires a valid JWT (`token` query param or `Authorization` header) matching the workflow owner.

### GitHub OAuth (optional)

Create a GitHub OAuth app with callback `http://localhost:5173/oauth/github/callback`, then set in `.env`:

```bash
GITHUB_CLIENT_ID=your_client_id
GITHUB_CLIENT_SECRET=your_client_secret
VITE_GITHUB_OAUTH_CLIENT_ID=your_client_id   # frontend build arg
```

Rebuild the stack so auth-service and frontend pick up the values. When configured, the login page shows **Continue with GitHub**.

Refresh an expired access token:

```Bash
curl -X POST http://localhost:8080/api/v1/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refreshToken":"YOUR_REFRESH_TOKEN"}'
```

## Core API Examples

Login

```Bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"demo","password":"demo"}'
```

Start document generation workflow

```Bash
curl -X POST http://localhost:8080/api/v1/workflows/document-generation \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer TOKEN" \
  -d '{
    "profileId": "PROFILE_ID",
    "jobId": "JOB_ID",
    "documentType": "COVER_LETTER"
  }'
```

Download PDF

```Bash
curl -L http://localhost:8080/api/v1/documents/DOCUMENT_ID/pdf \
-H "Authorization: Bearer TOKEN" \
-o document.pdf
```

Download DOCX

```Bash
curl -L http://localhost:8080/api/v1/documents/DOCUMENT_ID/docx \
-H "Authorization: Bearer TOKEN" \
-o document.docx
```

## Example Generated Document
```text
Dear Hiring Team,

I am excited to apply for the Senior Java Developer position at Company...

...
```

# Screenshots
  Profiles

![Profiles](docs/screenshots/profiles.png)

Jobs

![Jobs](docs/screenshots/jobs.png)

Documents

![Documents](docs/screenshots/documents.png)

Camunda Workflow

![Workflow](docs/screenshots/bpmn.png)

Metrics in Grafana

![Grafana](docs/screenshots/grafana.png)

## API Documentation

Swagger UI is available at:

| Service | Swagger URL |
|---|---|
| auth-service | http://localhost:8079/swagger-ui.html |
| profile-service | http://localhost:8081/swagger-ui.html |
| job-service | http://localhost:8082/swagger-ui.html |
| matching-service | http://localhost:8083/swagger-ui.html |
| ai-generation-service | http://localhost:8084/swagger-ui.html |
| document-service | http://localhost:8085/swagger-ui.html |
| workflow-service | http://localhost:8086/swagger-ui.html |
| email-service | http://localhost:8087/swagger-ui.html |

## Documentation

| Topic | Path |
|-------|------|
| Local development | [docs/runbook/local-development.md](docs/runbook/local-development.md) |
| Dashboard & UI pages | [docs/frontend/dashboard.md](docs/frontend/dashboard.md) |
| Email integration | [docs/email/email-integration.md](docs/email/email-integration.md) |
| API examples | [docs/api/api-examples.md](docs/api/api-examples.md) |
| System overview | [docs/architecture/system-overview.md](docs/architecture/system-overview.md) |
| Stack migration | [docs/architecture/stack-migration.md](docs/architecture/stack-migration.md) |

This project was built to demonstrate:

- Distributed systems design
- Event-driven architecture
- Workflow orchestration
- AI integration in enterprise systems
- Microservice communication
- Async processing patterns
- Modern fullstack architecture

## License
```text
# License

MIT License

Copyright (c) 2026 Evgenii Buianov

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

