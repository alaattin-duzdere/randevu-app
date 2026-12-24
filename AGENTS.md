# Randevu-App — Agent Guide

Multi-tenant online appointment scheduling platform. Backend lives at `apps/backend/` (Java 25, Spring Boot 4.0.1, PostgreSQL, Redis). Reply to the user in the user's language.

## Context Pointers

Read the matching doc before acting on its topic:

- **Finding modules, packages, or entry points** → `docs/INDEX.md`
- **Verifying or naming domain terms** → `GLOSSARY.md`
- **Changing entities, relations, enums, or business invariants** → `docs/DOMAIN_MODEL.md`
- **Writing controllers, services, Params/DTOs, mappers, exceptions, or security rules** → `docs/BACKEND_CONVENTIONS.md`
- **Touching schedules, availability slots, time-offs, or timezones** → `docs/TIME_SYSTEM_GUIDE.md`
- **Starting Docker DB/Redis, profiles, local JARs, or running tests** → `docs/LOCAL_DEV_AND_TESTING.md`
- **Checking architectural trade-offs or recording a new decision** → `docs/adr/`
- **Modifying verification flows, strategies, or spam filters** → `apps/backend/src/main/java/RandevuApp/domain/verification/VERIFICATION_MODULE.md`
- **Delegating bulk scans, log summaries, or large boilerplate to local LLM** → `docs/opencode-delegation.md`
- **Formatting git commits** → `.github/git-commit-instructions.md`

## Commands

Run Maven from `apps/backend/`:

```bash
./mvnw test-compile                    # Fast compile check (no DB/Redis required)
./mvnw test -Dtest=<TestClass>         # Targeted unit/slice test
./mvnw test                            # Full suite (requires Postgres + Redis)
```

If `com.authcore:auth-core-spring-boot-starter:1.0.0` fails to resolve, install the vendored JAR from `apps/backend/libs/` (exact command in `docs/LOCAL_DEV_AND_TESTING.md`).

## Non-Negotiable Rules

- **Layering:** Route calls `Controller` → Application Service (`I*Service`) → Domain Service (`I*DomainService`) → `Repository`. Pass immutable `Params` objects into domain services rather than raw request DTOs.
- **Soft delete:** Domain entities extend `BaseEntity` (`@SQLRestriction("is_deleted = false")`). Soft-delete via `isDeleted = true` instead of physical deletion. Partial unique indexes cannot be managed by Hibernate `ddl-auto` and live under `database/index/`.
- **Wall-clock time:** Store appointments, operating hours, overrides, and time-offs as wall-clock local time anchored to `business.time_zone` (IANA). Store audit and token expiry timestamps as UTC `Instant`. Exchange booking/slot timestamps over HTTP as `OffsetDateTime`.
- **Snapshot integrity:** Preserve frozen booking-time values on `Appointment` (`price`, `currency`, `timeZone`, customer snapshots) so later catalog/user edits leave historical bookings unchanged.
- **Error handling:** Throw `BaseApiException` subclasses backed by `ErrorCode` so `GlobalExceptionHandler` produces uniform `ApiErrorResponse` payloads.
- **Security & secrets:** Validate business ownership and roles explicitly on mutations. Keep `.env`, credentials, tokens, and API keys unread, unprinted, and uncommitted.
- **Verification:** Run real compile/test commands and report observed output only.
- **File edits:** Use native file-edit tools rather than bulk `sed`/`awk`/`perl`.

## Agent skills

### Issue tracker

Issues and specs are tracked in GitHub Issues (`alaattin-duzdere/randevu-app`) via the `gh` CLI. See `docs/agents/issue-tracker.md`.

### Domain docs

Single-context layout (`GLOSSARY.md` and `docs/adr/` at the repo root). See `docs/agents/domain.md`.
