# Freeze Booking Snapshots on Appointment

We copy `price`, `currency`, `timeZone`, `customerName`, `customerLastName`, and `customerPhone` onto `Appointment` at creation time, even though the row also holds foreign keys to `ServiceOffering`, `Business`, and `User`. Historical and in-flight bookings must reflect the terms agreed upon when the customer booked, regardless of later price edits, currency updates, timezone changes, or user profile changes.

## Considered Options

- **Join live `ServiceOffering` and `User` tables on read:** Avoids column duplication, but mutating a service price or customer phone number retroactively corrupts past appointment history.
- **Temporal / versioned catalog and user tables:** Preserves full history without denormalizing onto `Appointment`, but adds substantial schema and query complexity across every read path.

## Consequences

- `Appointment` responses read commercial and contact snapshots directly from the appointment row while still linking to the underlying entities for navigation and filtering.
- Snapshot population must remain centralized in the booking path (`AppointmentBookingService` and `AppointmentDomainServiceImpl.createEntity`) so all booking channels (customer, owner, admin) freeze identical fields.
