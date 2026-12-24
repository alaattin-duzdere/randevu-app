# Subscription-Level Billing Port and Multi-Provider Runtime

We abstract external B2B SaaS billing behind a subscription-level outbound port (`ISubscriptionBillingPort`) rather than a card-token charge port, starting with `iyzico` as the first adapter while binding each `Subscription` to its own `BillingProvider` via `PlanPriceProviderMapping`. Recurring billing schedules, card vaults, and Merchant-of-Record (MoR) tax flows must remain replaceable—including future migration to MoRs like Paddle or Stripe Billing—without disrupting active subscribers whose payment tokens cannot move across providers.

## Considered Options

- **App-managed recurring billing over a card-token charge port (`iyzico` CAPI / `PayTR` CAPI):** Gives full local control over coupons, proration, and interval switches, but requires building and operating a custom billing scheduler and dunning engine and is incompatible with MoR providers (such as Paddle) that disallow merchant-initiated raw token charges.
- **Single global active billing provider:** Simpler configuration, but switching providers later forces a hard cutover that breaks renewal webhooks and lifecycle management for existing active subscriptions on the previous provider.
- **Unified payment port covering both B2B SaaS and Phase 2 B2C appointment marketplace payments:** Merges legally and technically incompatible flows (e.g., Paddle AUP forbids physical appointment marketplace payments; TCMB 6493 sub-merchant escrow applies only to B2C).

## Consequences

- Each `Subscription` stores its owning `BillingProvider` (`IYZICO`, `MANUAL`, `INTERNAL`, and future `PADDLE`/`STRIPE`) and external references; a provider registry routes renewals, cancellations, and webhooks to the matching adapter at runtime.
- `PlanPrice` entries map to external provider price IDs through a separate `PlanPriceProviderMapping` table populated idempotently when an `Admin` publishes a plan or syncs a new provider.
- Provider-specific gaps—such as iyzico's lack of native subscription coupons and cross-interval (`MONTHLY` ↔ `YEARLY`) upgrades—are encapsulated inside the `iyzico` adapter (lazy discounted pricing plans plus webhook-driven `NEXT_PERIOD` revert on `ONCE`/`REPEATING` redemptions; period-end cancel plus new checkout for interval changes) so the domain remains provider-agnostic.
- Future Phase 2 B2C appointment payments will introduce a separate outbound port (`IMarketplacePaymentPort`).
