# Soft-Delete Core Domain Entities via BaseEntity and @SQLRestriction

Core business entities (`User`, `Business`, `Staff`, `ServiceCatalog`, `ServiceOffering`, `TimeOff`, `Appointment`, `AppointmentCancellation`, `RefreshToken`, `UserChangeRequest`, `UserNotificationPreference`) extend `BaseEntity` with `isDeleted` and Hibernate's `@SQLRestriction("is_deleted = false")`, whereas schedule templates (`BusinessSettings`, `BusinessOperatingHour`, `BusinessScheduleOverride`), join rows (`StaffService`), and expiring tokens (`PasswordResetToken`, `VerificationEntity`) do not. Core records require historical integrity and admin recovery, while high-churn configuration and token tables benefit from simpler physical replacement and purge semantics.

## Considered Options

- **Physical deletes everywhere:** Simpler unique constraints and queries, but breaks audit trails, cascades unpredictably across appointments, and prevents recovering accidentally deleted businesses or staff.
- **Soft delete on every table including join/token tables:** Uniform base class, but complicates orphan-removal updates on operating hours, staff-service links, and daily token cleanup.

## Consequences

- Standard JPA/Spring Data queries automatically filter out `is_deleted = true` rows; admin endpoints that inspect deleted records (such as `AdminBusinessController.getDeletedBusinesses`) require explicit native SQL or filter bypasses.
- Full unique constraints on soft-deleted tables (e.g. `business.slug`, `users.phone_number`, `service_catalogs.name`) still collide with soft-deleted rows unless replaced by PostgreSQL partial unique indexes (`WHERE is_deleted = false`).
