# Randevu-App Glossary

Shared domain vocabulary for the multi-tenant online appointment scheduling platform. Use these canonical terms across code, APIs, and discussions; keep this file free of implementation details.

## People & Identity

**User**:
A registered person on the platform who holds one or more roles and can act as a **Customer**, a **Business Owner**, or an **Admin**.
_Avoid_: Account, member, profile

**Customer**:
A **User** for whom an **Appointment** is booked at a **Business**.
_Avoid_: Client, guest, patient, buyer

**Business Owner**:
A **User** who owns and manages one or more **Businesses**, including their **Staff**, **Service Offerings**, and schedules.
_Avoid_: Merchant, tenant admin, proprietor

**Admin**:
A platform-level **User** with authority to manage global **Service Catalogs**, **Subscription Plans**, **Discounts**, and **Billing Policies**, and to oversee any **User**, **Business**, or **Appointment**.
_Avoid_: Superuser, operator

**Pending User**:
An unconfirmed registration held temporarily until phone **Verification** succeeds and creates a permanent **User**.
_Avoid_: Draft user, unverified account

**Staff**:
A worker belonging to a **Business** who performs assigned **Service Offerings** and has an individual availability schedule. A **Staff** member is distinct from a platform **User**.
_Avoid_: Employee, provider, specialist, barber

**User Change Request**:
A time-limited request by a **User** to replace their email address or phone number, taking effect only after **Verification** succeeds.
_Avoid_: Profile edit, contact update

## Business & Services

**Business**:
A multi-tenant commercial venue (such as a salon, clinic, or gym) owned by a **Business Owner** that offers **Service Offerings** and accepts **Appointments** in a single local time zone.
_Avoid_: Tenant, shop, store, organization, merchant

**Business Settings**:
Per-**Business** operational policies governing scheduling and cancellation, including slot duration and the **Cancellation Window**.
_Avoid_: Preferences, config

**Service Catalog**:
A platform-wide service template curated by an **Admin** with default name, duration, price, and currency that a **Business** can copy.
_Avoid_: Global service, master service, category

**Service Offering**:
A concrete bookable service offered by a specific **Business** with its own duration, price, and currency, either created custom or derived from a **Service Catalog**.
_Avoid_: Service, product, catalog item, treatment

**Staff Service Assignment**:
The link stating that a specific **Staff** member is qualified and permitted to perform a specific **Service Offering**.
_Avoid_: Skill, capability

## Scheduling & Availability

**Operating Hours**:
A **Business**'s recurring weekly open/closed template defined per day of the week in the **Business**'s wall-clock local time.
_Avoid_: Working hours, shift, calendar

**Schedule Override**:
A single-date exception (such as a holiday or special shift) that replaces a **Business**'s **Operating Hours** for that calendar date.
_Avoid_: Holiday, special hours, schedule exception

**Time Off**:
A blocked wall-clock period during which a specific **Staff** member is unavailable for bookings (such as lunch break, annual leave, sick leave, or personal time).
_Avoid_: Leave, break, vacation, unavailability

**Time Slot**:
A dynamically computed candidate booking window for a **Staff** member on a calendar date, derived from effective **Operating Hours** (or a **Schedule Override**) minus **Time Off** and **Blocking Appointments**.
_Avoid_: Opening, window, availability

## Appointments & Cancellations

**Appointment**:
A scheduled booking linking a **Customer**, a **Business**, a **Service Offering**, and a **Staff** member across a wall-clock start and end time in the **Business**'s local time zone.
_Avoid_: Booking, reservation, order, session

**Booking Snapshot**:
The frozen copy of booking-time values—price, currency, time zone, and **Customer** contact details—stored on an **Appointment** so later changes to the **Service Offering**, **Business**, or **User** never alter historical records.
_Avoid_: Historical copy, backup fields

**Blocking Appointment**:
An **Appointment** in a pending or confirmed state that occupies a **Staff** member's schedule and prevents overlapping bookings.
_Avoid_: Active booking, live appointment

**Cancellation Window**:
The minimum lead time before an **Appointment**'s start time within which a **Customer** can no longer self-cancel, configured in **Business Settings**.
_Avoid_: Cutoff, notice period, grace period

**Appointment Cancellation**:
The audit record attached to a cancelled **Appointment**, capturing when it was cancelled, who cancelled it, the reason, and an optional note.
_Avoid_: Cancellation log, void record

## Verification & Notifications

**Verification**:
A time-limited confirmation challenge (one-time code or link) issued for a specific purpose such as phone/email confirmation, password reset, or a **User Change Request**.
_Avoid_: Auth check, OTP, activation

**Notification Preference**:
A **User**'s per-category opt-in setting specifying which delivery channels (email, SMS, push) should receive notifications for that category.
_Avoid_: Alert setting, subscription

## Subscriptions & Billing

**Subscription Plan**:
An **Admin**-managed package defining the **Entitlements** granted to a subscribing **Business**.
_Avoid_: Tier, package, membership, product

**Plan Price**:
A billing-cycle and currency pricing option belonging to a **Subscription Plan**, specifying the recurring amount, billing interval, and optional trial duration.
_Avoid_: Pricing plan, rate, tariff, SKU

**Entitlement**:
A capacity limit, periodic usage quota, or feature capability granted by a **Subscription Plan** (such as maximum **Staff** count or monthly reminder SMS allowance).
_Avoid_: Limit, quota, permission, feature flag

**Subscription**:
A **Business**'s recurring enrollment in a **Subscription Plan** under a specific **Plan Price**, governing its active **Entitlements** and billing lifecycle.
_Avoid_: Membership, account plan, billing account

**Discount**:
An **Admin**-configured price reduction—either triggered by a promotional code or applied automatically to eligible **Plan Prices**—that lowers the billed amount for a **Subscription** over a defined duration.
_Avoid_: Voucher, offer, rebate, sale

**Billing Policy**:
**Admin**-managed platform-level configuration governing default onboarding plans, expiration fallback plans, and **Grace Period** duration without hardcoding business rules in code.
_Avoid_: Subscription config, marketing rule, tier rule

**Grace Period**:
A configurable tolerance window following a failed renewal payment during which a **Subscription** remains past due while preserving the **Business**'s active **Entitlements** before expiring.
_Avoid_: Retry window, buffer, leeway

**Subscription Snapshot**:
The frozen copy of billing-time pricing values—amount, currency, billing interval, and applied **Discount**—recorded on a **Subscription** so later **Plan Price** changes leave existing subscribers unaffected.
_Avoid_: Grandfathered price, frozen plan

**Entitlement Override**:
A per-**Business** adjustment granted by an **Admin** that overrides a specific **Entitlement** limit, quota, or capability beyond the **Business**'s active **Subscription Plan**.
_Avoid_: Custom quota, manual limit, exception

**Billing Provider**:
An external payment and recurring-billing processor (such as iyzico or Paddle) bound to a specific **Subscription** to execute checkouts, renewals, and lifecycle webhooks.
_Avoid_: Gateway, PSP, payment vendor

**Billing Invoice**:
An immutable charge record capturing the snapshot amount, currency, billing period, status, and **Billing Provider** reference for a **Subscription** payment, renewal, or refund.
_Avoid_: Receipt, payment log, transaction

**Billing Profile**:
A **Business**'s fiscal and invoicing identity—including legal title, tax or national identification number, tax office, billing address, and invoicing email—kept ready for statutory e-invoicing.
_Avoid_: Tax settings, company profile, invoice info

## Subscriptions & Billing

**Subscription**:
A **Business**'s active or historical enrollment in a **Subscription Plan**, governing its billing cycle, trial status, and **Entitlements**.
_Avoid_: Membership, account tier, package

**Subscription Plan**:
An **Admin**-managed commercial tier (free or paid) that defines **Plan Prices**, billing intervals, optional trial duration, and **Entitlements** for a **Business**.
_Avoid_: Package, tier, bundle

**Plan Price**:
A versioned, immutable price definition for a **Subscription Plan** and billing interval (monthly or annual) so later price changes never alter existing **Subscriptions**.
_Avoid_: Rate, tariff, fee

**Entitlement**:
A typed resource limit, periodic usage quota, or feature flag granted to a **Business** by its **Subscription Plan** (such as maximum **Staff** count or monthly reminder SMS quota).
_Avoid_: Limit, quota, permission, feature

**Coupon**:
An **Admin**-managed discount rule (percentage or fixed amount) with optional validity dates, redemption limits, and plan constraints that reduces the price of a **Subscription**.
_Avoid_: Voucher, promo, discount code
