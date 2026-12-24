# Data-Driven Billing Policies and Immutable Plan Prices

We separate billing mechanisms in code from commercial and marketing policies stored as data: `Admin` configures `BillingPolicy` (optional `defaultOnboardingPlanPriceId`, optional `fallbackPlanPriceId`, `gracePeriodDays`, `trialEligibilityScope`, and `maxTrialsPerOwner`), zero-price or trial-enabled `PlanPrice` records, and `Discount` rules without hardcoding free tiers, trial durations, or grace windows in application logic. `PlanPrice` amounts are immutable once published (grandfathered via `Subscription` pricing snapshots), while plan `Entitlement` definitions are evaluated live with optional per-`Business` `EntitlementOverride` entries.

## Considered Options

- **Hardcoded Free tier and fixed trial/grace constants in code:** Faster initial implementation, but couples marketing experiments (removing a free tier, changing trial eligibility from per-business to per-owner, adjusting grace period) to code changes and deployments.
- **Mutable `PlanPrice` rows edited in place:** Simpler admin CRUD, but silently alters renewal expectations for existing subscribers and conflicts with external billing providers (such as iyzico) whose pricing-plan amounts are immutable after creation.
- **Frozen `Entitlement` snapshots per `Subscription`:** Mirrors price grandfathering, but prevents `Admin` from rolling out plan quota improvements to existing customers on a tier without running migrations.

## Consequences

- The system must cleanly support `Business` instances with no active `Subscription` (`NONE` / `EXPIRED`) when `Admin` leaves default or fallback policies unset—enforcing a read-only soft-lock on new `Appointment` creation, resource writes, and reminder SMS without mutating `Business.active` or deleting existing data.
- Price changes create a new `PlanPrice` version and deactivate the old one (`active = false`) for new checkouts while preserving existing subscriptions' frozen price snapshots.
- Downgrading to a lower-limit plan applies soft enforcement: existing active `Staff` or `ServiceOffering` records stay intact, and only new creations or `active: false → true` reactivations are blocked until active counts drop below the entitlement limit.
- Capacity entitlements count only `active = true` (non-deleted) rows; periodic usage quotas reset on each subscription's monthly billing cycle anchor, blocking SMS on exhaustion with email fallback and notifying the `Business Owner`.
