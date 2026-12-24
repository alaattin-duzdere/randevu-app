# Domain Model & Business Invariants

Code-verified entity model, relationships, enum values, and domain invariants for Randevu-App (`development` branch). For domain vocabulary see `GLOSSARY.md`; for deep temporal/timezone rules see `docs/TIME_SYSTEM_GUIDE.md`.

## 1. Persistence & Base Conventions

### `BaseEntity` (`commons/model/BaseEntity.java`)
- Fields: `id` (`Long`, identity), `createdAt` (`Instant`, UTC, non-updatable), `updatedAt` (`Instant`, UTC), `isDeleted` (`boolean`).
- Annotated with `@SQLRestriction("is_deleted = false")`: all JPA queries automatically exclude soft-deleted rows.

### Entity Persistence Matrix

| Storage / Base | Entities / Tables |
| :--- | :--- |
| **PostgreSQL + `BaseEntity` (soft delete + audit)** | `User` (`users`), `UserChangeRequest` (`user_change_requests`), `RefreshToken` (`refresh_token`), `UserNotificationPreference` (`user_notification_preferences`), `Business` (`business`), `ServiceCatalog` (`service_catalogs`), `ServiceOffering` (`service_offering`), `Staff` (`staffs`), `TimeOff` (`time_off`), `Appointment` (`appointment`), `AppointmentCancellation` (`appointment_cancellation`) |
| **PostgreSQL, `Long` PK (no `BaseEntity`)** | `BusinessSettings` (`business_settings`), `BusinessOperatingHour` (`business_operating_hours`), `BusinessScheduleOverride` (`business_schedule_overrides`), `StaffService` (`staff_service`) |
| **PostgreSQL, `UUID` PK (no `BaseEntity`)** | `PasswordResetToken` (`password_reset_tokens`), `VerificationEntity` (`verification_tokens`, `jsonb` `metadata`) |
| **PostgreSQL `@ElementCollection` (no entity class)** | `user_roles` (`User.roles`, EAGER), `user_notification_preference_channels` (`UserNotificationPreference.channels`, EAGER) |
| **PostgreSQL `@Embeddable`** | `Address` (embedded into `business`: `city`, `district`, `full_address`, `latitude`, `longitude`, `location_provider`, `external_location_id`) |
| **Redis (`@RedisHash`)** | `PendingUser` (`pending_user`, keyed by `phoneNumber`, default TTL 15 min) |

## 2. Entity Groups & Key Fields

### 2.1 Identity & Auth
- **`User` (`users`)**: `email` (nullable), `phoneNumber` (non-null, unique), `password`, `firstName`, `lastName`, `gender` (default `NOT_SPECIFIED`), `roles` (`Set<Role>`, non-empty), `status` (default `ACTIVE`), `phoneVerifiedAt` (`Instant`), `emailVerifiedAt` (`Instant`).
  - Partial unique index (`database/index/email_partial_index.sql`): `idx_users_verified_email` enforces uniqueness on `users(email) WHERE email_verified_at IS NOT NULL`. Multiple unverified users may share an email until one verifies it.
- **`PendingUser` (Redis)**: Holds unverified registration data (`phoneNumber`, `firstName`, `lastName`, `email`, `password`, `gender`) until phone OTP verification creates the `User`.
- **`UserChangeRequest` (`user_change_requests`)**: `userId` (logical ref), `type` (`RequestType`), `newValue`, `expiresAt` (`Instant`). Applied to `User` only after `VerificationCompletedEvent`.
- **`RefreshToken` (`refresh_token`)**: `user`, `refreshToken`, `expiredDate` (`Instant`).
- **`PasswordResetToken` (`password_reset_tokens`)**: `UUID id`, `token` (unique), `user`, `expiryDate` (`Instant`).
- **`VerificationEntity` (`verification_tokens`)**: `UUID id`, `referenceId` (non-null), `userId` (nullable — null during `USER_REGISTRATION`), `type` (`VerificationType`), `purpose` (`VerificationPurpose`), `secret`, `expiresAt`, `confirmedAt`, `attemptCount`, `metadata` (`jsonb`). See `VERIFICATION_MODULE.md` for full flow.

### 2.2 Notifications
- **`UserNotificationPreference` (`user_notification_preferences`)**: `user`, `category` (`NotificationCategory`), `channels` (`Set<NotificationChannel>`). Unique constraint on `(user_id, category)`.

### 2.3 Business & Scheduling
- **`Business` (`business`)**: `name`, `businessType` (default `OTHER`), `address` (`@Embedded Address`), `slug` (unique), `timeZone` (IANA string, non-null), `description`, `active` (default `true`), `owner` (`User`), `businessSettings` (1:1).
- **`BusinessSettings` (`business_settings`)**: `slotDurationTime` (`Integer`), `cancellationWindowHours` (`Integer`, default `24`).
- **`BusinessOperatingHour` (`business_operating_hours`)**: `business`, `dayOfWeek` (`java.time.DayOfWeek`), `isClosed`, `openTime` (`LocalTime`), `closeTime` (`LocalTime`).
- **`BusinessScheduleOverride` (`business_schedule_overrides`)**: `business`, `targetDate` (`LocalDate`), `isClosed`, `openTime` (`LocalTime`), `closeTime` (`LocalTime`), `reason`.

### 2.4 Catalog, Offerings & Staff
- **`ServiceCatalog` (`service_catalogs`)**: Platform templates: `name` (unique, max 100), `description`, `durationInMinutes`, `price` (`BigDecimal(10,2)`), `currency` (`varchar(3)`, default `TRY`), `active` (default `true`).
- **`ServiceOffering` (`service_offering`)**: Business-owned bookable service: `business`, `catalogId` (nullable logical ref to `ServiceCatalog.id`), `name`, `description`, `durationInMinutes`, `price`, `currency` (`varchar(3)`, default `TRY`), `active` (default `true`).
- **`Staff` (`staffs`)**: `business`, `name` (`staff_name`), `title`, `email`, `phone`, `colorCode` (hex `#RRGGBB`), `photo`, `active` (default `true`).
- **`StaffService` (`staff_service`)**: Explicit join entity between `Staff` (`staff_id`) and `ServiceOffering` (`service_id`).
- **`TimeOff` (`time_off`)**: `staff`, `startTime` (`LocalDateTime`), `endTime` (`LocalDateTime`), `type` (`TimeOffType`), `note`.

### 2.5 Appointments & Cancellations
- **`Appointment` (`appointment`)**:
  - Links: `user` (customer), `business`, `staff`, `service` (`ServiceOffering`).
  - Time & status: `startTime` (`LocalDateTime`), `endTime` (`LocalDateTime`), `timeZone` (IANA snapshot), `appointmentStatus` (default `PENDING`).
  - Financial & customer snapshots: `price` (`BigDecimal(10,2)`), `currency` (`varchar(3)`, default `TRY`), `customerName`, `customerLastName`, `customerPhone`.
  - Cancellation: optional 1:1 `cancellation` (`AppointmentCancellation`, `cascade = ALL`, `orphanRemoval = true`).
- **`AppointmentCancellation` (`appointment_cancellation`)**: `appointment` (1:1, unique FK), `cancelledAt` (`LocalDateTime`), `cancelledByType` (`CancelledByType`), `cancelledByUserId` (logical ref to `User.id`), `cancellationReason` (max 100), `cancellationNote` (max 500).

## 3. Relationships & Logical Links

### JPA Foreign-Key Relationships
- `User` 1 : N `Business` (`business.owner_id`)
- `Business` 1 : 1 `BusinessSettings` (`business.business_settings_id`)
- `Business` 1 : N `BusinessOperatingHour`, `BusinessScheduleOverride`, `ServiceOffering`, `Staff`, `Appointment`
- `Staff` N : M `ServiceOffering` via `StaffService` (`staff_service`)
- `Staff` 1 : N `TimeOff`, `Appointment`
- `ServiceOffering` 1 : N `Appointment` (`appointment.service_id` — never `service_catalogs`)
- `User` 1 : N `Appointment`, `RefreshToken`, `PasswordResetToken`, `UserNotificationPreference`
- `Appointment` 1 : 0..1 `AppointmentCancellation` (`appointment_cancellation.appointment_id`)

### Logical References (No DB Foreign Key)
- `ServiceOffering.catalogId` → `ServiceCatalog.id` (nullable; custom services have `null`)
- `UserChangeRequest.userId` → `User.id`
- `VerificationEntity.userId` → `User.id` (nullable during pre-registration) and `referenceId` (`String`)
- `AppointmentCancellation.cancelledByUserId` → `User.id`

## 4. Code-Verified Enums

| Enum | Values |
| :--- | :--- |
| `AppointmentStatus` | `PENDING`, `CONFIRMED`, `REJECTED`, `CANCELLED`, `COMPLETED` |
| `CancelledByType` | `CUSTOMER`, `BUSINESS_OWNER`, `ADMIN`, `SYSTEM` |
| `BusinessType` | `HAIR_SALON`, `BARBERSHOP`, `BEAUTY_SALON`, `SPA`, `CLINIC`, `DENTAL_CLINIC`, `FITNESS`, `RESTAURANT`, `HOTEL`, `EDUCATION`, `OTHER` |
| `Role` | `ADMIN`, `USER`, `BUSINESS_OWNER` |
| `UserStatus` | `ACTIVE`, `INACTIVE`, `BANNED` |
| `Gender` | `NOT_SPECIFIED`, `MALE`, `FEMALE`, `EITHER` |
| `VerificationStatus` | `VERIFIED`, `NOT_VERIFIED`, `EXPIRED` *(computed helper, not persisted)* |
| `UserChangeRequest.RequestType` | `EMAIL_UPDATE`, `PHONE_UPDATE` |
| `TimeOffType` | `LUNCH_BREAK`, `ANNUAL_LEAVE`, `SICK_LEAVE`, `PERSONAL` |
| `NotificationCategory` | `EMAIL_VERIFICATION`, `LINK_VERIFICATION`, `CODE_VERIFICATION`, `SUBSCRIPTION`, `GENERAL_ANNOUNCEMENT`, `REMINDER`, `SECURITY_ALERT`, `PASSWORD_RESET` |
| `NotificationChannel` | `EMAIL`, `SMS`, `PUSH_NOTIFICATION` |
| `VerificationPurpose` | `GENERAL`, `USER_REGISTRATION`, `PHONE_VERIFICATION`, `EMAIL_VERIFICATION`, `PASSWORD_RESET`, `PHONE_CHANGE`, `EMAIL_CHANGE`, `TRANSACTION_CONFIRM` |
| `VerificationType` | `CODE`, `LINK` |
| `LocationProvider` | `MAPBOX`, `GOOGLE_PLACES`, `LOCATION_IQ`, `MANUAL`, `OTHER` |

## 5. Core Domain Invariants

### Appointment State Machine (`AppointmentDomainServiceImpl`)
- New appointments always start in `PENDING`.
- Valid transitions:
  - `PENDING` → `CONFIRMED`, `REJECTED`, `CANCELLED`
  - `CONFIRMED` → `COMPLETED`, `CANCELLED`
- Terminal states (`COMPLETED`, `CANCELLED`, `REJECTED`) cannot transition to any other state (`ConflictException`).
- Rescheduling a `CONFIRMED` appointment resets its status back to `PENDING`.

### Booking, Snapshots & Currency (`AppointmentBookingService`, `CurrencyCodeUtil`)
- Every appointment requires an existing `User`, `Business`, `Staff` belonging to that `Business`, and `ServiceOffering`.
- `endTime` is computed server-side as `localStartTime.plusMinutes(serviceOffering.getDurationInMinutes())`.
- `price`, `currency`, `timeZone`, and customer name/lastName/phone are frozen on `Appointment` at creation time.
- Currency codes are normalized to uppercase 3-letter ISO 4217 via `CurrencyCodeUtil` (default `TRY`).

### Availability & Conflict Rules (`AvailabilityDomainServiceImpl`)
- Effective daily hours: `BusinessScheduleOverride` for `targetDate` takes precedence over `BusinessOperatingHour` for `dayOfWeek`. Missing hours or `isClosed = true` yield no slots.
- Bookings must fall completely within `[openTime, closeTime]` of the same operating day (no overnight slots).
- Blocking statuses: `CONFIRMED` and `PENDING` (`CANCELLED`, `REJECTED`, and `COMPLETED` do not block).
- Overlap formula for both `TimeOff` and blocking `Appointment` intervals: `start < blockerEnd && end > blockerStart`.
- Rescheduling excludes the appointment's own `id` from conflict checks.
- **Current implementation note:** Slot stepping uses constant `SLOT_INCREMENT_MINUTES = 15` (does not yet read `BusinessSettings.slotDurationTime`).

### Cancellation Rules
- Customer self-cancellation (`UserAppointmentServiceImpl`) enforces `BusinessSettings.cancellationWindowHours` (default 24h) and throws `ConflictException` inside the window. *(Note: current code compares `LocalDateTime.now()` rather than business-zone local time.)*
- Business owner and admin cancellations bypass the cancellation window.
- Cancelling transitions status to `CANCELLED` and creates/updates the 1:1 `AppointmentCancellation` audit record.

### Staff Time-Off Rules (`TimeOffDomainServiceImpl`)
- `endTime` must be strictly after `startTime`.
- Overlapping `TimeOff` intervals for the same `Staff` are rejected (`ConflictException`).
