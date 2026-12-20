# Stack migration: Java 25 and Spring Boot 4

This note records the migration from the pre-upgrade baseline `6c59115` to the current stack. The goal was a portfolio demo that still starts with one Docker command and remains fully functional. Version bumps were kept only when the stack, tests, and demo stayed green.

## Plan

Approved scope:

- Move the backend to Java 25 and Spring Boot 4, with the matching Spring Cloud, Spring AI, Camunda, and springdoc lines.
- Keep the one-command Docker demo working without an OpenAI key.
- Raise unit-test coverage toward 100% line and branch, with a 95% JaCoCo line gate.
- Bump other technologies to a current stable version only when verification passed.
- Update documentation after the runtime stack was verified.

Out of scope:

- Frontend major upgrades that change routing or the sole TypeScript compiler.
- PostgreSQL 17/18, Tika 4, Testcontainers 2, Jaeger 2, and Camunda 8.11.
- Push, pull request, merge, or deploy.

## Was / became

Versions below are taken from `6c59115` and the current `pom.xml`, `compose.yaml`, Dockerfiles, `package.json`, and CI workflow.

| Area | Was | Became |
|------|-----|--------|
| Java | 21 | 25 |
| Spring Boot | 3.4.13 | 4.2.1 |
| Spring Cloud | 2024.0.3 | 2026.0.1 |
| Spring AI | 2.0.1 | 2.1.1 |
| springdoc | 2.8.14 | 3.3.0 |
| Camunda client / broker | `zeebe-client-java` 8.9.22, image `camunda/zeebe:8.6.8` | `camunda-client-java` 8.10.14, image `camunda/camunda:8.10.14` |
| Resilience4j | 2.4.0, `resilience4j-spring-boot3` | 2.4.0, `resilience4j-spring-boot4` |
| JaCoCo | 0.8.15, line gate 50% | 0.8.16, line gate 95% |
| Measured unit coverage | gate only | 100% line and 100% branch per module, excluding `*Application` |
| Testcontainers | 1.20.6 | 1.21.4 |
| Tika | 3.3.2 | 3.4.0 |
| commonmark | 0.29.0 | 0.33.0 |
| nimbus-jose-jwt | 10.10 | 10.11.1 |
| MinIO Java client | 8.5.17 | 8.5.17 |
| Apache POI | 5.5.1 | 5.5.1 |
| openhtmltopdf | 1.0.10 | 1.0.10 |
| Maven / runtime images | `maven:3.9.9-eclipse-temurin-21`, `eclipse-temurin:21-jre` | `maven:3.9.16-eclipse-temurin-25`, `eclipse-temurin:25-jre` |
| Kafka | `apache/kafka:4.1.2` | `apache/kafka:4.4.0` |
| PostgreSQL | `postgres:16` | `postgres:16` |
| LocalStack | `localstack/localstack:3.8` | `localstack/localstack:3.8` |
| Prometheus | `prom/prometheus:v3.11.3` | `prom/prometheus:v3.17.0` |
| Grafana | `grafana/grafana:13.1.0-25893932881` | `grafana/grafana:13.4.0` |
| Jaeger | `jaegertracing/all-in-one:1.76.0` | `jaegertracing/all-in-one:1.76.0` |
| Frontend build / serve | Node 22, nginx 1.27, CI Node 22 | Node 24, nginx 1.30, CI Node 24 |
| React / React DOM | 19.2.6 / 19.3.0 | 19.3.1 / 19.3.1 |
| React Router | 7.18.4 | 7.18.8 |
| Vite | 8.3.1 | 8.4.4 |
| Vitest | 5.0.2 | 5.1.2 |
| TypeScript | 6.0.3 for ESLint, TypeScript 7.0.2 alias for the production build | 6.0.3 for ESLint, TypeScript 7.1.2 alias for the production build |

Checkstyle plugin stayed at 3.6.0.

## Held back

These stayed on the verified line because a newer major was not proven against the one-command demo:

- MinIO Java client 8.6 / 9. The document service still uses 8.5.17 against LocalStack S3.
- Apache POI 5.5.1 and Tika 3.4.0. Tika 4 was not adopted.
- Testcontainers 1.21.4. Testcontainers 2 was not adopted.
- PostgreSQL 16, LocalStack 3.8, and Jaeger 1.76.0.
- Camunda 8.10.14.
- React Router 7. TypeScript 7 is used only for the production type-check; ESLint still uses the TypeScript 6 package required by `typescript-eslint`.
- jsdom 30.

## Problems and solutions

| Problem | What happened | Solution |
|---------|----------------|----------|
| Lombok on JDK 25 | Annotation processing is off by default on newer JDKs, so generated accessors disappeared. | Set `maven.compiler.proc=full` in the root `pom.xml`. |
| Boot 4 starters | Boot 4 split the old web starter. Services need the modular starters, including `spring-boot-starter-webmvc`. | Switched modules to the Boot 4 starters and test starters. |
| Jackson defaults | Boot 4 uses Jackson 3. Missing primitive fields and existing JSON contracts changed unless Jackson 2 defaults were restored. | Set `spring.jackson.use-jackson2-defaults: true` on the services. |
| Test mocks | `@MockBean` is no longer the Boot 4 test annotation. | Replaced controller test mocks with `@MockitoBean`. |
| Dual constructors | A Spring bean with both a public and a package constructor was not injected reliably. | Marked the production constructor with `@Autowired`. |
| Workflow HTTP client | Boot 4 does not auto-register `RestClient.Builder` from `spring-boot-starter-webmvc` alone. `workflow-service` failed to start. | Added `spring-boot-starter-restclient`. |
| AI service without a key | Spring AI 2 created `OpenAiDecisionModel` when `OPENAI_API_KEY` was empty, and `ai-generation-service` crashed. The demo must start with template fallback. | Excluded `OpenAiDecisionAutoConfiguration` and set `spring.ai.model.decision: none`. |
| Camunda 8.10 deploy | Camunda 8.10 enables authorizations by default. The local unprotected client had no grants, so BPMN deploy failed with `PERMISSION_DENIED`. | Set `CAMUNDA_SECURITY_AUTHORIZATIONS_ENABLED=false` in local compose. Secondary storage stays `none` for the engine-only broker. |
| Workflow could not reach profile and job services | Compose omitted `PROFILE_SERVICE_URL` and `JOB_SERVICE_URL`, so the container called localhost. Workflow start returned 500. | Added the Docker network URLs and `depends_on` for those services. |
| Kafka `Instant` fields | Spring Kafka `JsonSerializer` still uses Jackson 2. `DocumentGeneratedEvent.generatedAt` failed with `InvalidDefinitionException`. | Added `jackson-datatype-jsr310` to `common-lib` and a serializer round-trip test. |
| LocalStack healthcheck | The first `make up` failed because LocalStack was still starting when the health retries ended. | Raised LocalStack health `retries` to 20 and `start_period` to 90s. |
| Frontend image build | `make docker-build` used the repository root as context, so `nginx.conf` was missing. | Build the frontend image with context `frontend/web-app`. |
| Missing document object | After LocalStack was recreated, PostgreSQL still had metadata, but S3 content download returned 500. | Map `NoSuchKey` and `NoSuchBucket` to HTTP 404. |
| Coverage and gateway tests | Raising the gate exposed untested branches. A full verify while the stack was up also made `GatewaySecurityFilterChainTest` hit the live gateway on port 8080. | Added branch tests, then ran `mvn clean verify` with the stack stopped. |
| BPMN deploy before Camunda is ready | `make up` returns when containers start. Early BPMN deploy attempts can time out. | Keep deploy retries, and log the failure message. Workflow health can take about a minute. |

## Verification

The migrated stack was checked with:

- `mvn -B -ntp -f backend/pom.xml clean verify` in `maven:3.9.16-eclipse-temurin-25`, with the Docker stack stopped.
- Frontend lint, Vitest, production build, and `npm audit --omit=dev` on Node 24.
- Playwright UI specs and fullstack auth specs against the running stack.
- `make up`, service health endpoints, demo login, resume generation, document content, PDF, and DOCX.

## Remaining limitations

- Local Camunda authorizations are disabled only for the unprotected demo. That is not a production security setting.
- LocalStack Community does not keep S3 objects after the container is recreated. PostgreSQL metadata remains, and the old preview returns 404 until the document is generated again.
- Recreating one service can leave the gateway connected to the previous container IP until `api-gateway-service` is restarted.
- Full backend verify must run with the full stack stopped, because gateway tests use host port 8080.
- Host `make backend-verify` needs JDK 25. If the host JDK is older, run the Maven command in the Temurin 25 image.
