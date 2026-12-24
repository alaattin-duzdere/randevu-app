# Codebase & Documentation Index

Navigation map for Randevu-App (`development` branch). Use this file to locate modules, entry points, and reference docs without scanning the full tree.

## 1. Repository Layout

| Path | Role |
| :--- | :--- |
| `AGENTS.md` | Root agent instructions, commands, and context pointers |
| `GLOSSARY.md` | Canonical domain terminology and concept boundaries |
| `apps/backend/` | Spring Boot 4.0.1 / Java 25 backend service (`mvnw`, `pom.xml`, `Dockerfile`) |
| `apps/backend/libs/` | Vendored `auth-core-spring-boot-starter-1.0.0` JAR and POM |
| `database/index/` | Manual PostgreSQL DDL not managed by Hibernate (e.g. `email_partial_index.sql`) |
| `docker-compose.db.yaml` | Local PostgreSQL 17 + Redis stack |
| `docker-compose.yaml` | Full containerized stack (DB + Redis + backend) |
| `.github/git-commit-instructions.md` | Required git commit message format |
| `docs/` | Architecture, domain, convention, and operational docs |

## 2. Documentation Map

| Document | Open when working on… |
| :--- | :--- |
| `docs/DOMAIN_MODEL.md` | Entities, DB relations, enums, soft delete, snapshots, and domain invariants |
| `docs/BACKEND_CONVENTIONS.md` | Layering, `Params` objects, DTOs/mappers, exceptions, and security patterns |
| `docs/TIME_SYSTEM_GUIDE.md` | Operating hours, overrides, time-offs, availability slots, and timezone conversions |
| `docs/LOCAL_DEV_AND_TESTING.md` | Docker DB/Redis, Spring profiles, `.env`, local JAR install, and test execution |
| `docs/adr/` | Architectural decision records and trade-off history |
| `docs/opencode-delegation.md` | Delegating bulk reads, log summaries, or large boilerplate to local OpenCode LLM |
| `apps/backend/src/main/java/RandevuApp/domain/verification/VERIFICATION_MODULE.md` | Verification initiation/confirmation, strategies, filter chain, and Redis rate limiting |

## 3. Domain Modules (`apps/backend/src/main/java/RandevuApp/domain/`)

| Module | Controllers & Base Routes | Models | Key Services | Notes |
| :--- | :--- | :--- | :--- | :--- |
| `appointment` | `UserAppointmentController` (`/appointments`)<br>`BusinessOwnerAppointmentController` (`/businesses/{businessId}/appointments`)<br>`AdminAppointmentController` (`/admin/appointments`) | `Appointment`, `AppointmentCancellation`, `AppointmentStatus`, `CancelledByType` | `AppointmentBookingService`, `IUserAppointmentService`, `IBusinessOwnerAppointmentService`, `IAdminAppointmentService`, `IAppointmentDomainService` | Booking, reschedule, status transitions, cancellation records, `AppointmentSpecs` |
| `appointment/availability` | `AvailabilityController` (`/businesses/{businessId}/staff/{staffId}/availability`) | `TimeSlot` (record) | `IAvailabilityService`, `IAvailabilityDomainService` | Dynamic slot calculation & conflict checks; `TimeSlotMapper` converts to `OffsetDateTime` |
| `auth` | `AuthController` (`/auth`)<br>`AuthPasswordController` (`/auth`) | `RefreshToken`, `PasswordResetToken`, `SecurityUser`, `PendingUser` (`@RedisHash`) | `IAuthService`, `IAuthPasswordService`, `TokenBlacklistService`, `UserProvider` | OTP-backed registration via Redis `PendingUser`; JWT blacklist in Redis; password reset |
| `business` | `BusinessController` (`/businesses`)<br>`AdminBusinessController` (`/admin/businesses`)<br>`BusinessScheduleController` (`/businesses/{businessId}/schedule`)<br>`BusinessSettingsController` (`/businesses/{businessId}/settings`) | `Business`, `Address` (`@Embeddable`), `BusinessType`, `BusinessSettings`, `BusinessOperatingHour`, `BusinessScheduleOverride` | `IBusinessService`, `IAdminBusinessService`, `IBusinessDomainService`, `IBusinessScheduleService`, `IBusinessScheduleDomainService`, `IBusinessSettingsService`, `BusinessAccessChecker` | Multi-tenant root, geocoded address, weekly hours, date overrides, `BusinessSpecs` |
| `notification` | `NotificationPreferenceController` (`/notification-preferences`) | `UserNotificationPreference`, `NotificationCategory`, `NotificationChannel`, `NotificationRequest`, `VerificationNotificationRequest` | `INotificationService`, `IUserNotificationPreferenceService` | Strategy pattern: `EmailNotificationStrategy`, `SmsNotificationStrategy` |
| `service_catalog` | `ServiceCatalogController` (`/admin/services`) | `ServiceCatalog` | `IServiceCatalogService`, `IServiceCatalogDomainService` | Platform-wide service templates managed by admins |
| `service_offering` | `ServiceOfferingController` (`/services/templates`, `/businesses/{businessId}/services/**`) | `ServiceOffering` | `IServiceOfferingService`, `IServiceOfferingDomainService` | Business-specific services (custom or cloned from `ServiceCatalog`) |
| `staff` | `StaffController` (`/businesses/{businessId}/staff`)<br>`AdminStaffController` *(empty placeholder)* | `Staff`, `StaffService` | `IStaffService`, `IStaffDomainService` | Staff CRUD and `Staff` ↔ `ServiceOffering` assignments |
| `time_off` | `TimeOffController` (`/businesses/{businessId}/staff/{staffId}/time-offs`) | `TimeOff`, `TimeOffType` | `ITimeOffService`, `ITimeOffDomainService` | Staff unavailability blocks checked during slot calculation |
| `user` | `UserController` (`/users`)<br>`AdminUserController` (`/admin/users`) | `User`, `UserChangeRequest`, `Role`, `UserStatus`, `Gender`, `VerificationStatus` | `IUserService`, `IUserDomainService` | `UserVerificationListener` handles `VerificationCompletedEvent`; `UserSpecifications` |
| `verification` | `VerificationController` (`/verification`) | `VerificationEntity`, `VerificationPurpose`, `VerificationType`, `VerificationRequest`, `VerificationResult` | `VerificationService`, `TokenCleanupService`, `VerificationFilterChainManager` | Strategies (`Code`, `Link`), filters (`UserStatus`, `SpamProtection`), publishes `VerificationCompletedEvent` |

## 4. Non-Domain Backend Packages (`apps/backend/src/main/java/RandevuApp/`)

| Package | Responsibility & Key Files |
| :--- | :--- |
| `(root)` | `RandevuAppApplication.java` — Spring Boot bootstrap |
| `api/` | Standard error contract: `ApiErrorResponse`, `ErrorCode`, `ValidationErrorDetail` |
| `commons/` | Shared base & utilities: `BaseEntity`, `LocationProvider`, `CommonController` (`/common`), `TimeConverter`, `TimeZoneUtil`, `CurrencyCodeUtil`, `ContactFormatUtil`, `DataNormalizationUtil`, custom validators (`@ValidTimeZone`, `@ValidPhone`, `@ValidColorCode`) |
| `config/` | Spring configs (`OpenApiConfig`, `RedisConfig`, `RestClientConfig`) and `@ConfigurationProperties` (`AuthPasswordProperties`, `BusinessProperties`, `NotificationProperties`, `SecurityProperties`, `VerificationProperties`) |
| `exceptions/` | `BaseApiException`, `GlobalExceptionHandler`, plus `auth/`, `client/`, `server/`, `verification/` exception subclasses |
| `infrastructure/` | External adapters: `adapter/locationiq/LocationIqAdapter` (`IGeocodingPort` implementation) |
| `integration/` | Outbound ports & providers: `location/port/IGeocodingPort`, `sms/SmsSender`, `sms/MockSmsSender` |
| `security/` | `SecurityConfig` (stateless JWT filter chain, CORS, `/api/admin/**`), `JwtBlacklistFilter` |
| `utils/` | `SecurityUtils` — current authenticated user ID/principal extraction |
| `test/` | Dev/manual test controllers (`TestController`, `AppointmentTestController`) — whitelisted under `/test/**` |

## 5. Resources, Templates & Tests (`apps/backend/src/`)

- **Configuration:** `main/resources/application.properties` (base + `.env` import), `application-dev.properties` (`ddl-auto=update`, mock SMS), `application-prod.properties` (`ddl-auto=validate`).
- **Email templates (Thymeleaf):** `main/resources/templates/email/` (`code-verification.html`, `link-verification.html`, `password-reset.html`, `security-alert.html`, `verification.html`).
- **Tests:** `test/java/RandevuApp/RandevuAppApplicationTests.java` (full `@SpringBootTest` context smoke test).
