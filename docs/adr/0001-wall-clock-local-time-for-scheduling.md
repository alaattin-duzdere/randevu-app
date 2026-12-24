# Store Scheduling Timestamps as Wall-Clock Local Time

We store `Appointment` and `TimeOff` times as `LocalDateTime` (`TIMESTAMP WITHOUT TIME ZONE`) anchored to an IANA `time_zone` string (e.g. `Europe/Istanbul`), while storing audit and token-expiry timestamps as UTC `Instant` and exchanging booking/slot timestamps over HTTP as `OffsetDateTime`. Businesses operate on physical wall-clock time—an appointment booked for `09:00` in Istanbul must stay `09:00` even if government daylight-saving rules or server timezones change.

## Considered Options

- **Store all timestamps as UTC `Instant` / `TIMESTAMPTZ`:** Simpler uniform storage, but future DST rule changes silently shift already-booked wall-clock appointments by an hour.
- **Store `OffsetDateTime` directly:** Preserves the original offset at booking time, not the business's IANA timezone rules for future dates.

## Consequences

- API boundaries must convert between `OffsetDateTime` and business `LocalDateTime` through `TimeConverter` using `Business.timeZone` (see `docs/TIME_SYSTEM_GUIDE.md`).
- Hibernate and Jackson must stay pinned to UTC (`hibernate.jdbc.time_zone=UTC`, `spring.jackson.time-zone=UTC`) so JDBC does not shift wall-clock values using the host JVM timezone.
- Time-sensitive comparisons against `Appointment.startTime` (such as cancellation windows) must compute "now" in the appointment/business `ZoneId` rather than relying on host `LocalDateTime.now()`.
