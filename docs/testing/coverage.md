# Test coverage

## Backend (JaCoCo)

CI and local quality gate:

```bash
make backend-verify
# or
mvn -B -ntp -f backend/pom.xml clean verify
```

Host `make backend-verify` needs JDK 25. When the host JDK is older, run the same Maven command in `maven:3.9.16-eclipse-temurin-25`.

| Setting | Value |
|---------|--------|
| Tool | JaCoCo 0.8.16 (`backend/pom.xml`) |
| Gate | **≥ 95% line coverage** per module bundle |
| Measured unit-test result | **100% line and 100% branch coverage** per module |
| Excluded from gate | `*Application` main classes (all modules) |
| Extra exclusions | None |

HTML reports (after `verify`):

```text
backend/<module>/target/site/jacoco/index.html
```

CI uploads `backend/**/target/site/jacoco/` as the `jacoco-reports` artifact.

### Unit vs integration

| Kind | Location | Runs in |
|------|----------|---------|
| Unit / slice tests | `*Test.java` (Surefire) | `mvn test` / `verify` |
| Integration | `*IT.java` (Failsafe) | `mvn verify` only |

JaCoCo line and branch percentages above are measured from the Surefire unit/slice suite plus the Failsafe integration tests that run during `verify`. Application entrypoints stay excluded from the gate.

Current integration tests:

- `auth-service`: `AuthFlowIT` — register, login, refresh rotation, logout (Testcontainers Postgres)
- `document-service`: `DocumentPipelineSmokeIT` — event pipeline → Postgres + LocalStack S3 (Testcontainers)

### Test class counts (unit `*Test.java`)

| Module | Test classes |
|--------|----------------|
| common-lib | 12 |
| api-gateway-service | 7 |
| profile-service | 6 |
| job-service | 5 |
| matching-service | 11 |
| ai-generation-service | 17 |
| document-service | 10 |
| workflow-service | 14 |
| auth-service | 11 |
| email-service | 9 |

Camunda workers, HTTP clients, the workflow controller, and WebSocket handling are covered by unit tests. The 95% gate is the CI pass threshold; the current suite measures 100%.

## Frontend (Vitest)

```bash
make frontend-test
# or
cd frontend/web-app && npm test
```

| Setting | Value |
|---------|--------|
| Runner | Vitest 5 |
| Current unit tests | 4 files, 9 tests (`src/**/*.test.ts`) |
| Coverage gate | **None** (no `@vitest/coverage-v8` threshold in CI) |

E2E (Playwright) — not counted in unit coverage:

```bash
cd frontend/web-app && npm run test:e2e          # UI specs
cd frontend/web-app && npm run test:e2e:fullstack # @fullstack (needs compose.e2e.yaml or full stack)
```

## Suggested improvements (optional)

- Add Vitest coverage report in CI (informational, no hard gate).
- Prefer integration tests over widening JaCoCo excludes when adding Camunda/Kafka paths.
