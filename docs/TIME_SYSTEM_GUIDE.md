# Randevu-App: Comprehensive Time Architecture & Developer Guide

> **Audience:** Frontend Developers, Database Administrators, Backend Engineers, API Consumers.  
> **Target Scope:** Time representations, conversions across Client-Server-Database layers, timezone handling, business scheduling, and best practices.

---

## 1. Executive Summary & Core Philosophy

In an appointment scheduling platform, handling time is fundamentally different from a standard web application. In simple CRUD systems, everything is typically converted to UTC immediately. However, in appointment management:

1. **Businesses operate in physical, wall-clock local time:** When a barber or clinic in Istanbul sets their opening time to `09:00`, it means 9:00 AM on the wall clock in Istanbul—regardless of whether UTC is +03:00, or whether daylight saving time transitions occur.
2. **Customers may book from anywhere in the world:** A customer currently in London (UTC+0 or +1) booking an appointment with a clinic in Istanbul (UTC+3) must see slots clearly and book without timezone confusion.
3. **Audit records belong to universal time:** When an appointment was created, modified, or cancelled must be measured in universal epoch time (`Instant` / UTC).

To achieve this cleanly, our application enforces strict separation across **5 Temporal Data Types**, each serving a distinct purpose:

| Project Data Type | Java Type | PostgreSQL Storage Type | Wire Representation (JSON) | Primary Use Case |
| :--- | :--- | :--- | :--- | :--- |
| **Weekly Recurring Time** | `DayOfWeek` + `LocalTime` | `VARCHAR` + `TIME WITHOUT TIME ZONE` | `"09:00:00"` or `"09:00"` | Weekly business operating hours |
| **Calendar Date** | `LocalDate` | `DATE` | `"2026-11-15"` | Date-specific schedule overrides, slot groupings |
| **Wall-Clock Local Timestamp** | `LocalDateTime` | `TIMESTAMP WITHOUT TIME ZONE` | `"2026-11-15T09:00:00"` | `Appointment`, `TimeOff` (anchored to Business Timezone) |
| **Universal Epoch Instant** | `Instant` | `TIMESTAMPTZ` / `TIMESTAMP` | `"2026-11-15T06:00:00Z"` | `BaseEntity.createdAt`, `updatedAt`, Token expiries |
| **Zoned Transmission Timestamp** | `OffsetDateTime` | Not persisted directly (calculated) | `"2026-11-15T09:00:00+03:00"` | Client API inputs (`CreateAppointmentCommand`) & Slot responses (`TimeSlotResponse`) |
---

## 2. Deep Dive: Key Time Classes in the Project

### 2.1. [`BusinessOperatingHour.java`](file:///home/alaattinduzdere/alaattin-folder/New%20Things/AppDatalar/Projects/Randevu-App/apps/backend/src/main/java/RandevuApp/domain/business/model/BusinessOperatingHour.java)
- **Role:** Represents the baseline weekly schedule template of a business.
- **Fields:**
  - `dayOfWeek` (`DayOfWeek`): `MONDAY`, `TUESDAY`, ..., `SUNDAY`.
  - `isClosed` (`boolean`): If `true`, the business does not work on this day of the week.
  - `openTime` (`LocalTime`): Opening time (e.g. `09:00:00`), nullable if `isClosed = true`.
  - `closeTime` (`LocalTime`): Closing time (e.g. `18:00:00`), nullable if `isClosed = true`.
- **Key Semantics:**
  - Recurring: Repeats every week forever until modified.
  - No date attached: `09:00` does not belong to any specific day on the calendar; it is just a clock face time.

### 2.2. [`BusinessScheduleOverride.java`](file:///home/alaattinduzdere/alaattin-folder/New%20Things/AppDatalar/Projects/Randevu-App/apps/backend/src/main/java/RandevuApp/domain/business/model/BusinessScheduleOverride.java)
- **Role:** Explicitly overrides the weekly `BusinessOperatingHour` template for a specific calendar date (e.g., national holidays, special weekend shifts, single-day closures).
- **Fields:**
  - `targetDate` (`LocalDate`): The specific calendar date (e.g. `2026-11-20`).
  - `isClosed` (`boolean`): If `true`, the business is entirely closed on this date regardless of standard weekday hours.
  - `openTime` (`LocalTime`): Special opening time for this date (e.g. `10:00:00`).
  - `closeTime` (`LocalTime`): Special closing time for this date (e.g. `14:00:00`).
  - `reason` (`String`): Descriptive reason (e.g., `"Official Holiday"`, `"Renovation"`).
- **Priority:** In slot calculation, `BusinessScheduleOverride` always takes precedence over `BusinessOperatingHour` for that date.

### 2.3. [`TimeOff.java`](file:///home/alaattinduzdere/alaattin-folder/New%20Things/AppDatalar/Projects/Randevu-App/apps/backend/src/main/java/RandevuApp/domain/time_off/model/TimeOff.java)
- **Role:** Represents periods when a specific staff member is unavailable (vacation, sick leave, lunch break, personal appointment).
- **Fields:**
  - `startTime` (`LocalDateTime`): Start of the leave/break.
  - `endTime` (`LocalDateTime`): End of the leave/break.
  - `type` (`TimeOffType`): `VACATION`, `SICK_LEAVE`, `BREAK`, `PERSONAL`, etc.
  - `staff` (`Staff`): The staff member.
  - Inherits `BaseEntity` (`createdAt`, `updatedAt` as `Instant`).
- **Key Semantics:**
  - Interpreted in the context of the staff member's business timezone.
  - Actively blocks slot generation: Any slot overlapping with `startTime < slotEnd && endTime > slotStart` is rejected.

### 2.4. [`TimeSlot.java`](file:///home/alaattinduzdere/alaattin-folder/New%20Things/AppDatalar/Projects/Randevu-App/apps/backend/src/main/java/RandevuApp/domain/appointment/availability/model/TimeSlot.java)
- **Role:** Internal domain computational record (Java Record):
  ```java
  public record TimeSlot(LocalDateTime startTime, LocalDateTime endTime) {}
  ```
- **Key Semantics:**
  - Never stored directly in the database.
  - Generated dynamically by [`AvailabilityDomainServiceImpl`](file:///home/alaattinduzdere/alaattin-folder/New%20Things/AppDatalar/Projects/Randevu-App/apps/backend/src/main/java/RandevuApp/domain/appointment/availability/service/impl/AvailabilityDomainServiceImpl.java).
  - Uses 15-minute slot increments (`SLOT_INCREMENT_MINUTES = 15`) and requested service duration (`serviceDurationMinutes`).
  - Checked against all blockers (`TimeOff` records and existing active appointments in `PENDING` or `CONFIRMED` statuses).

### 2.5. [`TimeSlotResponse.java`](file:///home/alaattinduzdere/alaattin-folder/New%20Things/AppDatalar/Projects/Randevu-App/apps/backend/src/main/java/RandevuApp/domain/appointment/dto/TimeSlotResponse.java) & [`AvailableSlotsResponse.java`](file:///home/alaattinduzdere/alaattin-folder/New%20Things/AppDatalar/Projects/Randevu-App/apps/backend/src/main/java/RandevuApp/domain/appointment/dto/AvailableSlotsResponse.java)
- **Role:** The client-facing DTO for available booking intervals.
  ```java
  public record AvailableSlotsResponse(
      String timeZone,
      Map<LocalDate, List<TimeSlotResponse>> slots
  ) {}

  public record TimeSlotResponse(
      OffsetDateTime startTime,
      OffsetDateTime endTime
  ) {}
  ```
- **Key Semantics:**
  - Mapped from domain `TimeSlot` using [`TimeSlotMapper`](file:///home/alaattinduzdere/alaattin-folder/New%20Things/AppDatalar/Projects/Randevu-App/apps/backend/src/main/java/RandevuApp/domain/appointment/availability/mapper/TimeSlotMapper.java) and [`TimeConverter`](file:///home/alaattinduzdere/alaattin-folder/New%20Things/AppDatalar/Projects/Randevu-App/apps/backend/src/main/java/RandevuApp/commons/util/TimeConverter.java).
  - Turns wall-clock `LocalDateTime` into an unambiguous, offset-aware `OffsetDateTime` (`2026-11-02T09:00:00+03:00`).
  - Provides the business's IANA timezone identifier (e.g. `"Europe/Istanbul"`).

### 2.6. [`Appointment.java`](file:///home/alaattinduzdere/alaattin-folder/New%20Things/AppDatalar/Projects/Randevu-App/apps/backend/src/main/java/RandevuApp/domain/appointment/model/Appointment.java)
- **Role:** Represents a booked appointment.
- **Fields:**
  - `startTime` (`LocalDateTime`): The wall-clock appointment start time in the business timezone.
  - `endTime` (`LocalDateTime`): The wall-clock appointment end time in the business timezone.
  - `timeZone` (`String`): The business's IANA timezone ID (e.g. `"Europe/Istanbul"`), recorded explicitly to ensure historical accuracy even if business settings change later.
  - `price` (`BigDecimal`), `appointmentStatus` (`AppointmentStatus`), relations (`user`, `staff`, `business`, `service`).
  - Inherits `BaseEntity` (`createdAt`, `updatedAt` as `Instant`).

---

## 3. The 3-Tier Data Flow: Client ⟷ Server ⟷ Database

The diagram below illustrates how time flows through the entire stack during availability querying and appointment booking:

```mermaid
sequenceDiagram
    autonumber
    actor Frontend as Client / Frontend
    participant API as Spring Boot Controller
    participant Svc as Booking & Availability Services
    participant Conv as TimeConverter
    participant DB as PostgreSQL Database

    Note over Frontend, DB: Flow 1: Fetching Availability
    Frontend->>API: GET /businesses/1/staff/2/availability/slots?date=2026-11-02&serviceDurationMinutes=30
    API->>Svc: getAvailableSlotsForStaff(businessId=1, staffId=2, date=2026-11-02, duration=30)
    Svc->>DB: Query BusinessOperatingHour / ScheduleOverride for date
    Svc->>DB: Query TimeOff & Active Appointments (between openTime & closeTime)
    Svc->>Svc: Generate TimeSlot(LocalDateTime start, LocalDateTime end)
    Svc->>Conv: toOffset(slot.startTime, businessZoneId)
    Conv-->>Svc: OffsetDateTime ("2026-11-02T09:00:00+03:00")
    Svc-->>API: AvailableSlotsResponse(timeZone="Europe/Istanbul", slots={...})
    API-->>Frontend: HTTP 200 JSON with ISO-8601 with Offset

    Note over Frontend, DB: Flow 2: Booking an Appointment
    Frontend->>API: POST /appointments {"businessId": 1, "staffId": 2, "serviceId": 5, "startTime": "2026-11-02T09:00:00+03:00"}
    API->>Svc: book(CreateAppointmentCommand)
    Svc->>Conv: toLocal(command.startTime(), businessZoneId)
    Conv-->>Svc: LocalDateTime ("2026-11-02T09:00:00")
    Svc->>Svc: endTime = localStartTime.plusMinutes(service.duration)
    Svc->>Svc: validateSlotAvailability(no conflict with TimeOff or Appointments)
    Svc->>DB: INSERT INTO appointment (start_time, end_time, time_zone, ...) VALUES ('2026-11-02 09:00:00', '2026-11-02 09:30:00', 'Europe/Istanbul', ...)
    DB-->>Svc: Persisted Entity (with BaseEntity.createdAt Instant UTC)
    Svc-->>API: AppointmentResponse
    API-->>Frontend: HTTP 201 Created
```

---

## 4. Frontend Developer Guide

### 4.1. Core Rules for Frontend Engineers
1. **Never send ambiguous timestamps:** Always include timezone offset when creating an appointment (`"2026-11-02T09:00:00+03:00"` or UTC `"2026-11-02T06:00:00Z"`).
2. **Respect the Business Timezone:** The response includes `timeZone: "Europe/Istanbul"`. You should display times clearly labeled in the business's timezone, or give the user a toggle between "Business Time" and "My Time".
3. **Weekly schedules and daily overrides have NO timezone offsets:** When submitting or reading `BusinessOperatingHour` or `BusinessScheduleOverride`:
   - Dates are `YYYY-MM-DD` (e.g. `"2026-11-20"`).
   - Times are `HH:mm` or `HH:mm:ss` (e.g. `"09:00"` or `"18:30:00"`).

### 4.2. API Endpoints & Payloads

#### A. Fetching Available Slots
- **Request:**
  ```http
  GET /businesses/1/staff/2/availability/slots?date=2026-11-02&serviceDurationMinutes=30
  ```
- **Response Format:**
  ```json
  {
    "timeZone": "Europe/Istanbul",
    "slots": {
      "2026-11-02": [
        {
          "startTime": "2026-11-02T09:00:00+03:00",
          "endTime": "2026-11-02T09:30:00+03:00"
        },
        {
          "startTime": "2026-11-02T09:15:00+03:00",
          "endTime": "2026-11-02T09:45:00+03:00"
        }
      ]
    }
  }
  ```

#### B. Booking an Appointment
- **Request:**
  ```http
  POST /appointments
  Content-Type: application/json

  {
    "businessId": 1,
    "staffId": 2,
    "serviceId": 5,
    "startTime": "2026-11-02T09:00:00+03:00"
  }
  ```
  *(Note: You can pass any valid ISO-8601 offset string. For example, if your client is in UTC, `2026-11-02T06:00:00Z` points to the exact same instant as `09:00:00+03:00`).*

#### C. Setting Business Operating Hours
- **Request:**
  ```http
  PUT /businesses/1/schedule/operating-hours
  Content-Type: application/json

  {
    "operatingHours": [
      {
        "dayOfWeek": "MONDAY",
        "isClosed": false,
        "openTime": "09:00",
        "closeTime": "18:00"
      },
      {
        "dayOfWeek": "SUNDAY",
        "isClosed": true,
        "openTime": null,
        "closeTime": null
      }
    ]
  }
  ```

#### D. Creating Schedule Overrides (Holidays / Special Days)
- **Request:**
  ```http
  POST /businesses/1/schedule/overrides
  Content-Type: application/json

  {
    "targetDate": "2026-12-31",
    "isClosed": false,
    "openTime": "09:00",
    "closeTime": "13:00",
    "reason": "New Year's Eve Early Close"
  }
  ```

#### E. Creating Staff Time Off
- **Request:**
  ```http
  POST /businesses/1/staff/2/time-offs
  Content-Type: application/json

  {
    "startTime": "2026-11-10T12:00:00",
    "endTime": "2026-11-10T13:30:00",
    "type": "BREAK",
    "note": "Lunch & Dentist appointment"
  }
  ```

### 4.3. Frontend JavaScript / TypeScript Code Examples

#### Example 1: Formatting a Slot in Both Business Time and User Local Time (using standard `Intl`)
```typescript
interface Slot {
  startTime: string; // "2026-11-02T09:00:00+03:00"
  endTime: string;
}

function formatSlotDisplay(slot: Slot, businessTimeZone: string) {
  const dateObj = new Date(slot.startTime);

  // Business local time
  const businessTimeStr = new Intl.DateTimeFormat('en-US', {
    timeZone: businessTimeZone,
    hour: '2-digit',
    minute: '2-digit',
    hour12: false
  }).format(dateObj);

  // User's browser local time
  const userTimeStr = new Intl.DateTimeFormat('en-US', {
    hour: '2-digit',
    minute: '2-digit',
    hour12: false
  }).format(dateObj);

  return {
    businessTime: businessTimeStr, // "09:00"
    userTime: userTimeStr          // e.g. "07:00" if user is in Berlin (UTC+1)
  };
}
```

#### Example 2: Sending Selected Slot to Booking API
```typescript
async function bookSlot(businessId: number, staffId: number, serviceId: number, selectedSlot: Slot) {
  // Pass the exact startTime returned by the availability endpoint
  const payload = {
    businessId,
    staffId,
    serviceId,
    startTime: selectedSlot.startTime // "2026-11-02T09:00:00+03:00"
  };

  const response = await fetch('/appointments', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  });

  return await response.json();
}
```

---

## 5. Database Administrator (DBA) Guide

### 5.1. Database Schema Specifications

| Table | Column | SQL Type | Nullable | Description |
| :--- | :--- | :--- | :--- | :--- |
| `appointment` | `start_time` | `TIMESTAMP WITHOUT TIME ZONE` | `NOT NULL` | Business wall-clock start time |
| `appointment` | `end_time` | `TIMESTAMP WITHOUT TIME ZONE` | `NOT NULL` | Business wall-clock end time |
| `appointment` | `time_zone` | `VARCHAR(100)` | `NOT NULL` | IANA Timezone ID (`Europe/Istanbul`) |
| `appointment` | `created_at` | `TIMESTAMP WITH TIME ZONE` | `NOT NULL` | UTC creation timestamp (`BaseEntity`) |
| `appointment` | `updated_at` | `TIMESTAMP WITH TIME ZONE` | `NULL` | UTC last updated timestamp (`BaseEntity`) |
| `time_off` | `start_time` | `TIMESTAMP WITHOUT TIME ZONE` | `NOT NULL` | Staff time-off start time |
| `time_off` | `end_time` | `TIMESTAMP WITHOUT TIME ZONE` | `NOT NULL` | Staff time-off end time |
| `business_operating_hours`| `day_of_week` | `VARCHAR(20)` | `NOT NULL` | Enum: `MONDAY`, `TUESDAY`, etc. |
| `business_operating_hours`| `is_closed` | `BOOLEAN` | `NOT NULL` | Closed flag |
| `business_operating_hours`| `open_time` | `TIME WITHOUT TIME ZONE` | `NULL` | Daily opening time |
| `business_operating_hours`| `close_time` | `TIME WITHOUT TIME ZONE` | `NULL` | Daily closing time |
| `business_schedule_overrides` | `target_date` | `DATE` | `NOT NULL` | Specific calendar date |
| `business_schedule_overrides` | `is_closed` | `BOOLEAN` | `NOT NULL` | Closed flag on that date |
| `business_schedule_overrides` | `open_time` | `TIME WITHOUT TIME ZONE` | `NULL` | Special opening time |
| `business_schedule_overrides` | `close_time` | `TIME WITHOUT TIME ZONE` | `NULL` | Special closing time |
| `business` | `time_zone` | `VARCHAR(100)` | `NOT NULL` | IANA Timezone identifier |

### 5.2. Hibernate & Database Timezone Configuration
In [`application.properties`](file:///home/alaattinduzdere/alaattin-folder/New%20Things/AppDatalar/Projects/Randevu-App/apps/backend/src/main/resources/application.properties):
```properties
spring.jpa.properties.hibernate.jdbc.time_zone=UTC
spring.jackson.time-zone=UTC
```
- **Why this is critical:** PostgreSQL and JDBC drivers can attempt to shift `TIMESTAMP` values based on the host OS JVM timezone. Setting `hibernate.jdbc.time_zone=UTC` guarantees that timestamps are written and read verbatim without unwanted local JVM timezone offsets.

### 5.3. Recommended PostgreSQL Indexes for High Performance
To optimize availability slot calculation and overlap detection queries:

```sql
-- 1. Accelerates appointment conflict checking per staff member
CREATE INDEX idx_appointment_staff_time_status 
ON appointment (staff_id, start_time, end_time) 
WHERE appointment_status IN ('PENDING', 'CONFIRMED');

-- 2. Accelerates staff time-off conflict checking
CREATE INDEX idx_time_off_staff_range 
ON time_off (staff_id, start_time, end_time);

-- 3. Accelerates override lookups by business and date
CREATE INDEX idx_schedule_override_biz_date 
ON business_schedule_overrides (business_id, target_date);

-- 4. Operating hours lookup
CREATE UNIQUE INDEX uq_biz_day_of_week 
ON business_operating_hours (business_id, day_of_week);
```

### 5.4. Conflict Detection Logic (Mathematical Foundation)
Both Java and SQL queries in this project use the standard non-overlapping interval principle. Two intervals `[A_start, A_end]` and `[B_start, B_end]` overlap if and only if:
$$\text{A.start} < \text{B.end} \quad \text{AND} \quad \text{A.end} > \text{B.start}$$

In SQL:
```sql
SELECT a.* FROM appointment a
WHERE a.staff_id = :staffId
  AND a.appointment_status IN ('PENDING', 'CONFIRMED')
  AND a.start_time < :requestedEndTime
  AND a.end_time > :requestedStartTime;
```

---

## 6. Java Server Architecture & Core Components

### 6.1. [`TimeConverter.java`](file:///home/alaattinduzdere/alaattin-folder/New%20Things/AppDatalar/Projects/Randevu-App/apps/backend/src/main/java/RandevuApp/commons/util/TimeConverter.java)
Handles exact, lossless bidirectional transitions between `LocalDateTime` and `OffsetDateTime`:
```java
@Component
public class TimeConverter {
    // Used when building API responses (e.g. TimeSlotResponse)
    public OffsetDateTime toOffset(LocalDateTime local, ZoneId zone) {
        return local.atZone(zone).toOffsetDateTime();
    }

    // Used when receiving API requests (e.g. CreateAppointmentCommand)
    public LocalDateTime toLocal(OffsetDateTime offset, ZoneId zone) {
        return offset.atZoneSameInstant(zone).toLocalDateTime();
    }
}
```

### 6.2. IANA Time Zone Validation
Businesses must supply a valid IANA timezone identifier (e.g. `"Europe/Istanbul"`, `"America/New_York"`, `"Asia/Tokyo"`).
- Validated via [`@ValidTimeZone`](file:///home/alaattinduzdere/alaattin-folder/New%20Things/AppDatalar/Projects/Randevu-App/apps/backend/src/main/java/RandevuApp/commons/validator/ValidTimeZone.java) and [`TimeZoneValidator`](file:///home/alaattinduzdere/alaattin-folder/New%20Things/AppDatalar/Projects/Randevu-App/apps/backend/src/main/java/RandevuApp/commons/annotation/TimeZoneValidator.java) using `ZoneId.getAvailableZoneIds().contains(value)`.
- Client applications can query the complete list of valid timezones via:
  ```http
  GET /common/timezones
  ```
- Fallback: If a business timezone is missing or invalid, the backend falls back to `app.business.default-timezone` (`Europe/Istanbul`).

---

## 7. Common Pitfalls & FAQ

### Q1: Why doesn't `Appointment.java` use `Instant` or `OffsetDateTime` directly in the database?
**Answer:** A salon or doctor appointment is conceptually a "local wall-clock" agreement. If a business says "We open at 09:00", an appointment booked for 09:00 AM in Istanbul must remain 09:00 AM regardless of changes in daylight saving laws, server timezone reconfigurations, or database migrations. Storing `LocalDateTime` alongside `time_zone` guarantees that the appointment time is anchored to the business's physical wall-clock.

### Q2: Can a customer in London book an appointment in Istanbul?
**Answer:** Yes. The availability API sends:
`"startTime": "2026-11-02T09:00:00+03:00"`.  
The London frontend can convert this to London time (`06:00 UTC+0`) for the customer's personal calendar, while booking directly with the exact ISO-8601 offset string.

### Q3: What happens if an appointment crosses midnight?
**Answer:** In this project, `validateSlotAvailability` requires:
$$\text{requestedStartTime} \ge \text{openTime} \quad \text{AND} \quad \text{requestedEndTime} \le \text{closeTime}$$
Appointments are bounded within the same operating day.

### Q4: How are Daylight Saving Time (DST) changes handled?
**Answer:** Because we use IANA timezone identifiers (`Europe/Istanbul`, `Europe/London`, etc.) with `ZoneId` and `atZoneSameInstant()`, Java's `java.time` engine automatically accounts for historical and future DST transitions when converting between `OffsetDateTime` and `LocalDateTime`.
