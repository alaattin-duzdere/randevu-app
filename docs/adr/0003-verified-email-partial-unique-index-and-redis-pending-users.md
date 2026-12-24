# Stage Pending Registrations in Redis and Enforce Verified-Only Email Uniqueness

We hold unconfirmed signups in Redis as `PendingUser` (`@RedisHash`, 15-minute TTL) until phone OTP verification completes, and we enforce email uniqueness in PostgreSQL only for verified addresses via a manual partial unique index (`database/index/email_partial_index.sql`: `WHERE email_verified_at IS NOT NULL`) rather than a JPA `unique = true` column constraint. This prevents unverified or abandoned signups from polluting `users` or squatting on someone else's email address.

## Considered Options

- **Insert `PENDING` rows directly into `users` with a full unique constraint on `email`:** Simpler infrastructure (no Redis hash), but allows account squatting on unverified emails and requires periodic cleanup jobs for abandoned signups.
- **Application-level uniqueness checks without a database index:** Vulnerable to race conditions under concurrent verification requests.

## Consequences

- Hibernate `ddl-auto` cannot create PostgreSQL partial unique indexes; `database/index/email_partial_index.sql` must be executed manually on fresh databases and kept in sync when a migration tool (Flyway/Liquibase) is adopted.
- Redis is a hard runtime dependency for user registration as well as JWT blacklisting and verification rate limiting.
- `users.email` stays nullable without a JPA `unique = true` annotation; re-adding `unique = true` on `User.email` would break this model.
