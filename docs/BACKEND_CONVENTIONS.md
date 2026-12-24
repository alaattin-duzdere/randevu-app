# Backend Conventions & Architecture Patterns

Concrete coding patterns and guardrails observed in `apps/backend/` (`development` branch). Consult before adding or refactoring controllers, services, DTOs, mappers, exceptions, or security rules.

## 1. Module Layout & Layering

Organize each feature under `domain/<module>/`:

```
domain/<module>/
├── controller/       # REST endpoints, input validation, SecurityUtils / @PreAuthorize
├── dto/              # Immutable Java record request/response/filter DTOs
├── mapper/           # Manual Spring @Component mappers
├── model/            # JPA entities, @Embeddable, enums
├── repository/       # Spring Data JPA repositories + *Specs (JpaSpecificationExecutor)
└── service/
    ├── I*Service.java          # Application service interface
    ├── I*DomainService.java    # Domain service interface
    ├── impl/                   # Implementations
    └── params/                 # Immutable Java record Params / Criteria objects
```

### Layer Responsibilities
- **Controller:** Parses HTTP inputs, triggers `@Valid`, resolves current user via `SecurityUtils`, enforces `@PreAuthorize`, delegates to Application Service (`I*Service`), and returns response DTOs or `Page<T>` directly (no success envelope wrapper). Use `@ResponseStatus` for non-200 codes (e.g. `HttpStatus.CREATED`).
- **Application Service (`I*Service`):** Owns `@Transactional` boundaries (`@Transactional(readOnly = true)` for reads), orchestrates across multiple `I*DomainService`s, checks ownership/permissions, assembles `Params` records, and maps entities to response DTOs before returning.
- **Domain Service (`I*DomainService`):** Owns single-domain entity creation (`createEntity(Params)`), persistence wrappers, domain invariants/state transitions, and `Specification` queries. Accepts immutable `Params`/Criteria records and domain entities—never HTTP request DTOs.
- **JPA Open-In-View is disabled (`spring.jpa.open-in-view=false`):** Map all lazy associations inside `@Transactional` methods; never return JPA entities from controllers.

## 2. Java, DI, DTOs & Mappers

- **Dependency injection:** Always use constructor injection via Lombok `@RequiredArgsConstructor` and `private final` fields (no `@Autowired` field injection).
- **DTOs & Params:** Write all request/response DTOs, filters, and `Params` objects as immutable Java `record`s. Add Lombok `@Builder` on records with many fields (e.g. `CreateAppointmentParams`, `AppointmentFindCriteria`).
- **Mappers are manual `@Component` classes — do NOT use MapStruct `@Mapper`:** Although `org.mapstruct:mapstruct` remains in `pom.xml` as a temporary dependency, `mapstruct-processor` is not configured in `maven-compiler-plugin`. Write explicit `@Component` mapper classes (`*Mapper`).
- **Dynamic queries:** Use `JpaSpecificationExecutor` with a dedicated `*Specs` builder class (see `AppointmentSpecs`, `BusinessSpecs`, `BusinessScheduleOverrideSpecs`, `UserSpecifications`).

## 3. Validation & Shared Utilities

Reuse existing validators and normalizers under `commons/` before adding new ones:

- **Bean Validation annotations:** `@ValidTimeZone`, `@ValidPhone`, `@ValidColorCode`.
- **Utilities:** `TimeConverter`, `TimeZoneUtil`, `CurrencyCodeUtil`, `ContactFormatUtil`, `DataNormalizationUtil`.
- **Pagination & filtering:** Bind query filters with `@ModelAttribute` + `@PageableDefault(...) Pageable pageable`.

## 4. Error Handling

- Throw subclasses of `BaseApiException` (`exceptions/{auth,client,server,verification}/`), each backed by an `ErrorCode`.
- `GlobalExceptionHandler` (`@RestControllerAdvice`) translates `BaseApiException`, Bean Validation (`MethodArgumentNotValidException`, `ConstraintViolationException`), `MissingServletRequestParameterException`, JWT/Security exceptions, and `DataIntegrityViolationException` into uniform `ApiErrorResponse(code, message, details)` payloads with the `HttpStatus` defined on `ErrorCode`.
- Prefer `InvalidInputException`, `ResourceNotFoundException`, `ConflictException`, `OwnerMismatchException`, `ForbiddenException`, etc. over raw `IllegalArgumentException` or `RuntimeException`.
- Reuse or add an `ErrorCode` entry rather than building ad-hoc error maps in controllers.

## 5. Security, Auth & Multi-Tenant Authorization

- **Stateless JWT pipeline (`SecurityConfig`):** `JwtBlacklistFilter` (Redis revocation check) runs before `JwtAuthenticationFilter` (`auth-core-spring-boot-starter`), before `UsernamePasswordAuthenticationFilter`.
- **Public routes:** Configured via indexed array properties `auth-core.whitelist[i]` in `application.properties`.
- **Current user identity:** Always resolve the acting user via `SecurityUtils.getCurrentUserId()` / `SecurityUtils.getCurrentUser()` on self-service and owner endpoints—never trust a client-supplied `userId` for actor identity.
- **Explicit role & ownership checks:**
  - **Admin endpoints:** Always annotate with `@PreAuthorize("hasRole('ADMIN')")`. *(Gotcha: `SecurityConfig` currently matches `/api/admin/**`, whereas admin controllers are mapped under `/admin/**`—do not rely on URL-level security alone.)*
  - **Business-owner mutations:** Enforce ownership either declaratively with `@PreAuthorize("hasRole('BUSINESS_OWNER') and @businessAccess.isOwner(#businessId)")` (`BusinessAccessChecker`) or explicitly in the service via `businessDomainService.validateBusinessOwner(business, ownerId)` (throws `OwnerMismatchException`).

## 6. Integrations, Events & Configuration

- **Ports & Adapters:** Place outbound integration contracts under `integration/<area>/` (e.g. `IGeocodingPort`, `SmsSender`) and concrete vendor adapters under `infrastructure/adapter/<vendor>/` (e.g. `LocationIqAdapter`) or `integration/` (e.g. `MockSmsSender`).
- **Domain events:** Use Spring `ApplicationEventPublisher` + `@EventListener` for cross-module reactions (see `VerificationCompletedEvent` → `UserVerificationListener`).
- **Typed configuration:** Bind application properties through `@ConfigurationProperties` classes under `config/` rather than scattering `@Value` annotations.

## 7. Git Commits

Format commit messages per `.github/git-commit-instructions.md` (`type(scope): summary` followed by concise bullet points).
