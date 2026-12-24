# Architecture Decision Records (ADRs)

Short records explaining **why** hard-to-reverse, non-obvious architectural choices were made. Code remains the source of truth for *what* the system does.

## Index

- [0001-wall-clock-local-time-for-scheduling.md](0001-wall-clock-local-time-for-scheduling.md) — Store scheduling timestamps as business wall-clock `LocalDateTime` + IANA `time_zone` rather than UTC.
- [0002-frozen-booking-snapshots-on-appointment.md](0002-frozen-booking-snapshots-on-appointment.md) — Freeze price, currency, timezone, and customer contact snapshots on `Appointment`.
- [0003-verified-email-partial-unique-index-and-redis-pending-users.md](0003-verified-email-partial-unique-index-and-redis-pending-users.md) — Stage unconfirmed signups in Redis and enforce email uniqueness via a PostgreSQL partial index.
- [0004-soft-delete-via-base-entity-and-sql-restriction.md](0004-soft-delete-via-base-entity-and-sql-restriction.md) — Soft-delete core domain entities via `BaseEntity` (`@SQLRestriction`) while keeping ephemeral/schedule tables lean.
- [0005-subscription-level-billing-port-and-multi-provider-runtime.md](0005-subscription-level-billing-port-and-multi-provider-runtime.md) — Abstract B2B subscriptions behind a subscription-level port (`ISubscriptionBillingPort`) with runtime multi-provider routing.
- [0006-data-driven-billing-policy-and-immutable-plan-prices.md](0006-data-driven-billing-policy-and-immutable-plan-prices.md) — Keep commercial subscription rules data-driven in `BillingPolicy`, freeze `PlanPrice` snapshots, and evaluate plan `Entitlement`s live.

## Adding or Superseding an ADR

Only add an ADR when a decision is **hard to reverse**, **surprising without context**, and **the result of a real trade-off**. Use sequential `NNNN-slug.md` numbering. When a decision changes, write a new ADR citing the old approach in Considered Options and remove the superseded file.
