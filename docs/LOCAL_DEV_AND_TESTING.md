# Local Development, Docker & Testing Guide

Operational runbook for building, running, and verifying `apps/backend/` (`development` branch). Never read, print, or commit `.env` files.

## 1. Prerequisites

- **JDK 25** (project targets `<java.version>25</java.version>`).
- **Docker & Docker Compose** (for PostgreSQL 17 and Redis).
- **Vendored `auth-core` JAR** installed into the local Maven repository (`~/.m2`).

### Install `auth-core-spring-boot-starter` (one-time per machine)

If Maven fails to resolve `com.authcore:auth-core-spring-boot-starter:1.0.0`, install the vendored artifact from `apps/backend/libs/`:

```bash
cd apps/backend
./mvnw install:install-file \
  -Dfile=libs/auth-core-spring-boot-starter-1.0.0.jar \
  -DpomFile=libs/auth-core-spring-boot-starter-1.0.0.pom
```

## 2. Environment Files

Two `.env` files serve different run modes (templates are committed as `.env.example`):

| File | Template | Used By | Key Differences |
| :--- | :--- | :--- | :--- |
| `.env` (repo root) | `.env.example` | `docker compose` | Defines `POSTGRES_USER`, `POSTGRES_PASSWORD`, `POSTGRES_DB`, `DATABASE_PORT`, and container env vars. `docker-compose.yaml` builds `SPRING_DATASOURCE_URL` and `SPRING_DATA_REDIS_URL` internally. |
| `apps/backend/.env` | `apps/backend/.env.example` | Local `./mvnw spring-boot:run` / IDE | Imported via `spring.config.import=optional:file:.env[.properties]`. Must explicitly set `SPRING_DATASOURCE_URL` (pointing to `localhost:<DATABASE_PORT>`) and `SPRING_DATA_REDIS_URL` (`redis://localhost:6379`). |

## 3. Starting Infrastructure & Application

### Option A: DB & Redis in Docker + Backend Locally (Recommended for dev)

```bash
# 1. Start PostgreSQL 17 (host port ${DATABASE_PORT}) and Redis (6379)
docker compose -f docker-compose.db.yaml up -d

# 2. Run Spring Boot backend locally (defaults to 'dev' profile)
cd apps/backend
./mvnw spring-boot:run
```

### Option B: Full Containerized Stack

```bash
docker compose up -d --build   # First run or after code changes
docker compose up -d           # Subsequent runs
docker compose down            # Stop containers (preserves postgres_data volume)
```

### Useful Local Endpoints

- Health check: `http://localhost:8080/actuator/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

## 4. Spring Profiles & Schema Management

| Setting | Base (`application.properties`) | `dev` (local default) | `prod` (`docker-compose.yaml` default) |
| :--- | :--- | :--- | :--- |
| `spring.jpa.hibernate.ddl-auto` | `none` | `update` | `validate` |
| SMS provider | *(commented)* | `mock` (`MockSmsSender`) | external config |
| Security logging | `INFO` | `DEBUG` | `WARN` |
| `application.cors.allowed-origins` | *(unset)* | `${FRONTEND_URL:http://localhost:3000}` | **Must be supplied externally** *(injected by `SecurityConfig` via `@Value` without a fallback)* |

### Manual SQL Indexes (`database/index/`)

Hibernate `ddl-auto` cannot create PostgreSQL partial unique indexes. After initial schema creation—and before production deployments—apply:

```bash
psql "$SPRING_DATASOURCE_URL" -f database/index/email_partial_index.sql
```

This drops any full unique constraint on `users.email` and creates `idx_users_verified_email` (`WHERE email_verified_at IS NOT NULL`).

## 5. Build & Test Commands

Run all Maven commands from `apps/backend/`:

```bash
# Fast compile check for main + test sources (NO DB, Redis, or .env required)
./mvnw test-compile

# Run a specific unit or slice test class
./mvnw test -Dtest=MyServiceTest

# Run a single test method
./mvnw test -Dtest=MyServiceTest#shouldRejectOverlappingSlot

# Full test suite (requires running Postgres + Redis + valid env vars)
./mvnw test

# Package JAR skipping tests
./mvnw package -DskipTests
```

### Testing Notes for Agents
- Prefer pure JUnit 5 + Mockito unit tests for domain/application service logic so verification runs fast without requiring Docker.
- `RandevuAppApplicationTests` is a `@SpringBootTest` smoke test that boots the full Spring context; running `./mvnw test` without PostgreSQL, Redis, and required env properties (`SPRING_DATASOURCE_*`, `SPRING_DATA_REDIS_URL`, `JWT_SECRET_KEY`, `SPRING_MAIL_*`, `LOCATIONIQ_API_KEY`) will fail during context startup.
- When Docker services are unavailable, verify with `./mvnw test-compile` and targeted unit tests (`-Dtest=...`), and explicitly report which checks ran.
