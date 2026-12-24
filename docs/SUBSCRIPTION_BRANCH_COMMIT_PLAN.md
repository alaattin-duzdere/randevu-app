# Subscription & Billing — Ticket Gruplandırma, Branch ve Commit Planı

Bu doküman, **`#20` (Business Subscription & Payment Billing — Phase 1 — B2B SaaS)** epik kapsamındaki GitHub ticketlarının (`#21`–`#35`) bağımlılık grafiğine göre mantıksal branchlere ayrılmasını, her branch içindeki commit sırasını ve PR/merge akışını tanımlar.

- **Hedef ana geliştirme branch'i:** `development`
- **Branch isimlendirme standardı:** `feat/backend/<kebab-case>` / `chore/backend/<kebab-case>` (mevcut repo PR geçmişiyle uyumlu)
- **Commit formatı:** [`.github/git-commit-instructions.md`](../.github/git-commit-instructions.md) (Conventional Commits başlığı + katman bazlı madde listesi)
- **Epik:** `#20` — Business Subscription & Payment Billing (Phase 1 — B2B SaaS)

---

## 1. Mevcut Çalışma Alanı (Working Tree) Durumu — Faz 0 Ön Hazırlık

Planı uygulamaya başlamadan önce lokal `development` branch'indeki mevcut durumun temiz biçimde ayrıştırılması gerekir:

1. **Lokal `development` üzerinde zaten commitli (`origin/development` ilerisinde 3 commit):**
   - `ba61c1c` — `fix(appointment): align AppointmentTestController return types with AvailableSlotsResponse`
   - `0269d0e` — `test(backend): add Testcontainers PostgreSQL + MockMvc harness and UTC Clock bean (#21)`
   - `f86c7db` — `refactor(test): address code-review findings for integration test harness (#21)`
   - *Durum:* `#21` GitHub'ta **CLOSED**. Bu commitler `origin/development`'a push edilerek (veya bir hazırlık PR'ı ile) tüm feature branchlerinin temiz ortak tabanı haline getirilmelidir.
2. **Çalışma alanında (uncommitted) bekleyen 3 ayrı grup:**
   - **Grup A — Dokümantasyon & ADR'ler (Faz 0'a gitmeli):**
     - `AGENTS.md`, `GLOSSARY.md`, silinen `apps/backend/agents.md`, `docs/` (`INDEX.md`, `DOMAIN_MODEL.md`, `BACKEND_CONVENTIONS.md`, `TIME_SYSTEM_GUIDE.md`, `LOCAL_DEV_AND_TESTING.md`, `opencode-delegation.md`, `docs/agents/*`, `docs/adr/0001..0006`, `docs/research/payment-providers.md`, şema görseli) ve bu plan dokümanı (`docs/SUBSCRIPTION_BRANCH_COMMIT_PLAN.md`).
   - **Grup B — `#22` implementasyonu (Branch 1'e gitmeli):**
     - `apps/backend/src/main/java/RandevuApp/domain/subscription/**`
     - `apps/backend/src/main/java/RandevuApp/integration/billing/**`
     - `apps/backend/src/main/java/RandevuApp/config/BillingProperties.java`
     - `apps/backend/src/main/java/RandevuApp/exceptions/client/PlanPriceImmutableException.java`
     - `apps/backend/src/main/java/RandevuApp/exceptions/server/BillingProviderException.java`
     - `apps/backend/src/main/java/RandevuApp/api/ErrorCode.java`
     - `apps/backend/src/main/resources/application.properties`
     - `database/index/plan_price_provider_mapping_partial_index.sql`
     - `apps/backend/src/test/java/RandevuApp/domain/subscription/**`, `integration/billing/**`, `support/*`, `application-test.properties`
   - **Grup C — Commit edilmemesi önerilen kopya dosyalar:**
     - `skills/system/run-workflow/SKILL.md` ve `apps/backend/skills/system/run-workflow/SKILL.md` (yerleşik Antigravity sistem skill kopyaları — commit edilmeden önce çalışma alanından temizlenmesi önerilir).

> **Önerilen ayrıştırma sırası:** Önce Grup A dosyaları `chore/backend/docs-and-architecture-guides` (veya doğrudan `development` hazırlık commiti) olarak commitlenip `development` güncellenir; ardından kalan Grup B (`#22`) değişiklikleri `git checkout -b feat/backend/subscription-catalog-and-policy` ile doğrudan **Branch 1**'e taşınır.

---

## 2. Branch Bağımlılık Haritası

```mermaid
flowchart TD
    F0["Faz 0: development sync + docs/ADRs<br/>(#21 kapalı + repo docs)"]
    B1["Branch 1: feat/backend/subscription-catalog-and-policy<br/>#22 → #24 → #25"]
    B2["Branch 2: feat/backend/business-billing-profile<br/>#23"]
    B3["Branch 3: feat/backend/subscription-core-lifecycle<br/>#26 → #27"]
    B4["Branch 4: feat/backend/subscription-entitlements-and-quotas<br/>#28 → #30 → #32"]
    B5["Branch 5: feat/backend/subscription-discounts-and-checkout<br/>#29 → #31"]
    B6["Branch 6: feat/backend/billing-webhooks-invoices-and-dunning<br/>#33 → #34"]
    B7["Branch 7: feat/backend/iyzico-billing-adapter<br/>#35"]

    F0 --> B1
    F0 --> B2
    B1 --> B3
    B3 --> B4
    B3 --> B5
    B2 --> B6
    B5 --> B6
    B4 -. "NotificationCategory.SUBSCRIPTION ortak enum (önerilen merge sırası)" .-> B6
    B6 --> B7
```

---

## 3. Özet Branch Tablosu

| Faz | Branch Adı | Ticketlar | Base Branch | Ön Koşul (Merge) | Paralel Çalışma |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Faz 0** | `chore/backend/docs-and-architecture-guides` | `#21` *(kapalı)* + Docs/ADR | `development` | Yok | İlk adım |
| **Branch 1** | `feat/backend/subscription-catalog-and-policy` | `#22`, `#24`, `#25` | `development` | Faz 0 | **Branch 2 ile paralel** |
| **Branch 2** | `feat/backend/business-billing-profile` | `#23` | `development` | Faz 0 | **Branch 1 ile paralel** |
| **Branch 3** | `feat/backend/subscription-core-lifecycle` | `#26`, `#27` | `development` | Branch 1 | Merkez düğüm |
| **Branch 4** | `feat/backend/subscription-entitlements-and-quotas` | `#28`, `#30`, `#32` | `development` | Branch 3 | **Branch 5 ile paralel** |
| **Branch 5** | `feat/backend/subscription-discounts-and-checkout` | `#29`, `#31` | `development` | Branch 3 | **Branch 4 ile paralel** |
| **Branch 6** | `feat/backend/billing-webhooks-invoices-and-dunning` | `#33`, `#34` | `development` | Branch 2 + Branch 5 *(tercihen Branch 4)* | Sıralı |
| **Branch 7** | `feat/backend/iyzico-billing-adapter` | `#35` | `development` | Branch 6 | Son faz |

---

## 4. Branch Bazlı Detaylı Gruplandırma ve Commit Planı

### Faz 0 — `chore/backend/docs-and-architecture-guides`
- **Kapsam:** `#21` *(lokalde commitli)* + proje dokümantasyonu, sözlük ve ADR-0001..0006.
- **Amaç:** Tüm sonraki feature branchlerinin ortak test altyapısı (`AbstractIntegrationTest`, `Clock`) ve mimari kurallarla (`ADR-0005`, `ADR-0006`) başlamasını sağlamak.
- **Commit Planı:**
  1. *(Mevcut lokal commitler `development` üzerinde kalır veya push edilir: `ba61c1c`, `0269d0e`, `f86c7db`)*
  2. **Commit 0.1 — Repo dokümantasyonu ve ADR'ler:**
     ```text
     docs(repo): add architecture guides, glossary, ADRs, and subscription branch plan
      - Replace apps/backend/agents.md with root AGENTS.md and GLOSSARY.md
      - Add backend conventions, domain model, time system, local dev, and index docs
      - Record ADR-0001 through ADR-0006 covering scheduling, snapshots, soft delete, and billing architecture
      - Add payment provider research notes and subscription branch/commit plan
     ```

---

### Branch 1 — `feat/backend/subscription-catalog-and-policy`
- **Ticketlar:** `#22`, `#24`, `#25`
- **Base:** `development` (Faz 0 sonrası)
- **Blockerlar:** `#21` (kapalı)
- **Neden birlikte gruplandı?**
  - Üç ticket birlikte **Admin Ticari Katalog ve Platform Politikası** katmanını oluşturur.
  - `#22` plan/fiyat kataloğunu ve `ISubscriptionBillingPort` iskeletini kurar; `#24` aynı plan modellerine ve admin/public katalog yanıtlarına `Entitlement` ekler; `#25` ise `#22`'deki plan publish senkronizasyonunun hedef provider'ını data-driven `BillingPolicy.activeBillingProvider` üzerinden çözer.
  - Sonraki çekirdek abonelik yaşam döngüsü (`#26`) doğrudan bu üçlünün tamamına bağımlıdır.
- **Commit Sırası ve Mesaj Şablonları:**
  1. **Commit 1.1 (`#22`) — Çalışma alanındaki hazır kod:**
     ```text
     feat(subscription): implement subscription plan catalog and billing port skeleton (#22)
      - Add SubscriptionPlan, PlanPrice, and PlanPriceProviderMapping entities with partial unique index
      - Implement AdminSubscriptionPlanController and PublicBillingCatalogController with draft/publish/archive lifecycle
      - Add ISubscriptionBillingPort, BillingProviderRegistry, Internal/Manual local adapters, and BillingProperties
      - Enforce immutable published plan prices via PlanPriceImmutableException and BillingProviderException
      - Add FakeSubscriptionBillingPort and integration/unit tests for catalog and registry behavior
     ```
  2. **Commit 1.2 (`#24`):**
     ```text
     feat(subscription): add admin plan entitlement configuration (#24)
      - Add EntitlementKey and PlanEntitlement persistence model with capacity, quota, boolean, and unlimited semantics
      - Implement Admin endpoints to configure and live-update entitlements on subscription plans per ADR-0006
      - Expose plan entitlements in Admin and public catalog responses
      - Add MockMvc and Testcontainers integration tests for plan entitlement CRUD and validation
     ```
  3. **Commit 1.3 (`#25`):**
     ```text
     feat(subscription): implement admin platform billing policy configuration (#25)
      - Add BillingPolicy entity and singleton configuration management for onboarding, fallback, grace period, and trials
      - Validate defaultOnboardingPlanPriceId and fallbackPlanPriceId against active published zero-price or cardless-trial prices
      - Wire plan publish synchronization to resolve target BillingProvider from BillingPolicy.activeBillingProvider
      - Add Admin GET/PUT policy endpoints and integration tests covering nullable policies and validation errors
     ```

---

### Branch 2 — `feat/backend/business-billing-profile`
- **Ticketlar:** `#23`
- **Base:** `development` (Faz 0 sonrası)
- **Blockerlar:** `#21` (kapalı)
- **Paralel Çalışma:** Branch 1 ile tamamen bağımsızdır, paralel geliştirilip merge edilebilir.
- **Neden ayrı branch?**
  - `#23` yalnızca `#21`'e bağımlıdır ve yalnızca `#33` (faturalama/webhook snapshot) için ön koşuldur.
  - Türk vergi/GİB e-Fatura uyumlu (VKN/TCKN doğrulamalı) 1:1 `Business` fatura profili izole, küçük ve hızlı incelenebilir bir PR'dır.
- **Commit Sırası ve Mesaj Şablonu:**
  1. **Commit 2.1 (`#23`):**
     ```text
     feat(subscription): implement business billing profile management (#23)
      - Add BusinessBillingProfile entity (1:1 with Business) with taxpayer type, VKN/TCKN, tax office, address, and e-invoice fields
      - Enforce 10-digit VKN + tax office for COMPANY and 11-digit TCKN for INDIVIDUAL profiles with uniform ApiErrorResponse errors
      - Add Business Owner GET/PUT billing profile endpoints with strict business ownership authorization
      - Add MockMvc and Testcontainers integration tests for CRUD, fiscal validation, and multi-tenant isolation
     ```

---

### Branch 3 — `feat/backend/subscription-core-lifecycle`
- **Ticketlar:** `#26`, `#27`
- **Base:** `development` (Branch 1 merge sonrası)
- **Blockerlar:** `#22`, `#25` (Branch 1)
- **Neden birlikte gruplandı?**
  - `#26` çekirdek `BusinessSubscription` aggregate'ini, tekil canlı abonelik partial unique index'ini, onboarding kancasını, trial kullanım defterini (`BusinessTrialUsage`), ücretsiz/kartsız deneme kaydını ve zamanlanmış süre dolumu işleyicisini kurar.
  - `#27` aynı `BusinessSubscription` çekirdeği ve abonelik servisleri üzerine Admin `MANUAL` atama/uzatma/iptal ve filtreli sayfalama gözetimini ekler.
  - İki ticket birlikte ödeme geçidi gerektirmeyen **uçtan uca abonelik yaşam döngüsünü** tamamlar ve sonraki iki paralel kolu (Branch 4 ve Branch 5) açar.
- **Commit Sırası ve Mesaj Şablonları:**
  1. **Commit 3.1 (`#26`):**
     ```text
     feat(subscription): implement core subscription lifecycle and onboarding enrollment (#26)
      - Add BusinessSubscription with frozen snapshot fields, BusinessTrialUsage ledger, and single-live-subscription partial unique index
      - Hook Business creation into BillingPolicy.defaultOnboardingPlanPriceId for automatic INTERNAL enrollment
      - Implement Business Owner self-service free/cardless-trial enrollment, current subscription inspection, and period-end cancellation
      - Add Clock-driven scheduled expiration processor with fallbackPlanPriceId support
      - Add integration tests for onboarding, PER_BUSINESS/PER_OWNER trial limits, partial index, cancellation, and expiry
     ```
  2. **Commit 3.2 (`#27`):**
     ```text
     feat(subscription): add admin manual subscription assignment and oversight (#27)
      - Implement Admin endpoints to assign, extend, and cancel MANUAL subscriptions with custom period and snapshot terms
      - Handle live subscription conflict detection and superseding rules cleanly
      - Add paginated, filtered Admin subscription listing and detail inspection endpoints
      - Add integration tests for manual lifecycle operations, conflict handling, pagination filters, and ADMIN authorization
     ```

---

### Branch 4 — `feat/backend/subscription-entitlements-and-quotas`
- **Ticketlar:** `#28`, `#30`, `#32`
- **Base:** `development` (Branch 3 merge sonrası)
- **Blockerlar:** `#24` (Branch 1), `#26` (Branch 3)
- **Paralel Çalışma:** Branch 5 (`#29`, `#31`) ile tamamen paralel geliştirilebilir.
- **Neden birlikte gruplandı?**
  - Bağımlılık grafiğinde birebir doğrusal bir dikey zincir oluşturur: `#28` → `#30` → `#32`.
  - `#28` efektif entitlement çözümlemesini ve Admin override mekanizmasını kurar; `#30` Soft-Lock ve aktif kapasite sınırlarını (`MAX_STAFF`, `MAX_SERVICE_OFFERINGS`) mevcut modüllere uygular; `#32` aylık billing-anchor kullanım sayaçlarını (`MONTHLY_APPOINTMENTS`, `MONTHLY_REMINDER_SMS` + email fallback) ekler.
  - *Not:* PR boyutunun büyümesi istenmezse `#32` opsiyonel olarak ayrı bir takip branch'ine (`feat/backend/subscription-usage-quotas`) ayrılabilir; ancak 3 atomik commit ile tek PR halinde de temiz bir dikey teslimat oluşturur.
- **Commit Sırası ve Mesaj Şablonları:**
  1. **Commit 4.1 (`#28`):**
     ```text
     feat(subscription): implement effective entitlement resolution and admin overrides (#28)
      - Add EntitlementOverride entity and Admin CRUD/revocation endpoints with optional UTC expiry
      - Implement centralized effective entitlement resolver merging live plan entitlements with active overrides via Clock
      - Expose Business Owner effective entitlement summary endpoint distinguishing plan defaults and overrides
      - Add integration tests for override precedence, timed expiry, live plan edits, and security rules
     ```
  2. **Commit 4.2 (`#30`):**
     ```text
     feat(subscription): enforce soft-lock and active capacity entitlements across domain flows (#30)
      - Enforce non-destructive read-only Soft-Lock (SUBSCRIPTION_REQUIRED) on Staff, ServiceOffering, and Appointment mutations
      - Enforce MAX_STAFF and MAX_SERVICE_OFFERINGS on creation, batch catalog cloning, and false-to-true reactivation
      - Preserve operational existing records on downgrade via Soft Enforcement per ADR-0006 without mutating Business.active
      - Add end-to-end MockMvc integration tests across Staff, ServiceOffering, and Appointment flows
     ```
  3. **Commit 4.3 (`#32`):**
     ```text
     feat(subscription): add billing-anchor monthly usage quotas and SMS email fallback (#32)
      - Add SubscriptionUsageCounter with monthly billing-anchor windows and atomic SQL conditional increment
      - Enforce MONTHLY_APPOINTMENTS on booking and MONTHLY_REMINDER_SMS on reminder SMS dispatch via optional NotificationRequest.businessId
      - Suppress SMS on quota exhaustion or Soft-Lock with EMAIL fallback and once-per-window SUBSCRIPTION owner alert
      - Surface current-window usage counts in Business Owner entitlement summary and add Clock-driven integration tests
     ```

---

### Branch 5 — `feat/backend/subscription-discounts-and-checkout`
- **Ticketlar:** `#29`, `#31`
- **Base:** `development` (Branch 3 merge sonrası)
- **Blockerlar:** `#26` (Branch 3)
- **Paralel Çalışma:** Branch 4 (`#28`, `#30`, `#32`) ile tamamen paralel geliştirilebilir.
- **Neden birlikte gruplandı?**
  - `#29` indirim/kupon ve fiyat önizleme motorunu + `DiscountRedemption` modelini kurar; `#31` bu indirim modelini doğrudan ücretli checkout, kartlı deneme, upgrade (`NOW`), downgrade (`NEXT_PERIOD`) ve interval değişim akışlarında kullanır.
  - İkisi birlikte **Ticari Checkout & Plan Değişikliği** dikeyini oluşturur (tümü `FakeSubscriptionBillingPort` ile doğrulanır).
- **Commit Sırası ve Mesaj Şablonları:**
  1. **Commit 5.1 (`#29`):**
     ```text
     feat(subscription): add discount management, checkout price preview, and 100% forever local activation (#29)
      - Add Discount and DiscountRedemption models supporting promo codes, auto-apply campaigns, duration types, and caps
      - Implement Admin discount CRUD/deactivation endpoints and surface active auto-apply discounts in public catalog
      - Add Business Owner checkout price preview with no-stacking precedence and trial-aware discount cycle reporting
      - Support local INTERNAL activation for 100% FOREVER discounts and add integration tests
     ```
  2. **Commit 5.2 (`#31`):**
     ```text
     feat(subscription): implement paid subscription checkout and plan change flows (#31)
      - Add Business Owner paid checkout initiation via ISubscriptionBillingPort with PENDING_CHECKOUT snapshot and pending discount redemption
      - Implement same-interval upgrade (NOW), same-interval downgrade (NEXT_PERIOD with pendingPlanPrice), and cross-interval switch orchestration
      - Propagate period-end cancellation to the subscription's bound BillingProvider via BillingProviderRegistry
      - Add end-to-end integration tests using FakeSubscriptionBillingPort covering checkout, trials, upgrades, downgrades, and multi-provider routing
     ```

---

### Branch 6 — `feat/backend/billing-webhooks-invoices-and-dunning`
- **Ticketlar:** `#33`, `#34`
- **Base:** `development` (Branch 2 + Branch 5 merge sonrası; ortak `NotificationCategory.SUBSCRIPTION` için Branch 4'ün de merge edilmiş olması önerilir)
- **Blockerlar:** `#23` (Branch 2), `#31` (Branch 5)
- **Neden birlikte gruplandı?**
  - `#33` harici provider'dan gelen asenkron webhook olaylarını (imza doğrulama, idempotent inbox, immutable fatura + frozen Billing Profile snapshot, yenileme ilerletme, `ONCE`/`REPEATING` indirim revert) işler.
  - `#34` aynı webhook ödeme başarısızlığı / kurtarma olayları üzerine `PAST_DUE` dunning, `gracePeriodDays` yönetimi, zamanlanmış grace sonrası expiration/fallback ve `NotificationCategory.SUBSCRIPTION` yaşam döngüsü bildirimlerini tamamlar.
  - Birlikte **Asenkron Faturalama, Tahsilat ve Yaşam Döngüsü Bildirimleri** katmanını eksiksiz hale getirir.
- **Commit Sırası ve Mesaj Şablonları:**
  1. **Commit 6.1 (`#33`):**
     ```text
     feat(subscription): implement billing webhooks, idempotent inbox, invoices, and discount reversion (#33)
      - Add public /webhooks/billing/{provider} endpoint with raw-body constant-time signature verification
      - Persist BillingWebhookEvent inbox with unique (billing_provider, external_event_id) idempotency guard
      - Record immutable BillingInvoice snapshots freezing BusinessBillingProfile fiscal fields at invoice time
      - Advance subscription periods, apply scheduled pendingPlanPrice downgrades, and revert completed ONCE/REPEATING discounts
      - Add Business Owner and Admin invoice/webhook history endpoints and integration tests
     ```
  2. **Commit 6.2 (`#34`):**
     ```text
     feat(subscription): implement dunning grace period, scheduled post-grace expiry, and lifecycle notifications (#34)
      - Transition subscriptions to PAST_DUE on renewal failure with data-driven gracePeriodDays and recovery back to ACTIVE
      - Extend scheduled lifecycle processor to expire or move PAST_DUE subscriptions to fallbackPlanPriceId after grace period
      - Publish decoupled domain events dispatching NotificationCategory.SUBSCRIPTION alerts for trial, renewal, dunning, and expiry
      - Add Clock-driven integration tests verifying gracePeriodDays=0/positive, recovery, fallback, and notifications
     ```

---

### Branch 7 — `feat/backend/iyzico-billing-adapter`
- **Ticketlar:** `#35`
- **Base:** `development` (Branch 6 merge sonrası)
- **Blockerlar:** `#34` (Branch 6)
- **Neden ayrı branch?**
  - ADR-0005 gereği üçüncü parti ödeme sağlayıcı detayları tamamen infrastructure adaptör katmanında izole edilir.
  - Tüm domain ve port sözleşmesi Branch 1–6 ile test edilip oturduktan sonra somut `iyzico` HTTP/HMAC adaptörü, bulk katalog senkronizasyonu ve protokol contract testleri tek, temiz ve denetlenebilir bir PR olarak eklenir.
- **Commit Sırası ve Mesaj Şablonu:**
  1. **Commit 7.1 (`#35`):**
     ```text
     feat(billing): implement concrete iyzico billing provider adapter and contract tests (#35)
      - Implement IyzicoSubscriptionBillingAdapter for BillingProvider.IYZICO with typed configuration properties
      - Add shared product provisioning, idempotent pricing plan sync, and Admin bulk provider catalog sync endpoint
      - Support card-backed trials, lazy discounted pricing plan provisioning, same-interval upgrades, cancellation, and discount reversion
      - Verify X-IYZ-SIGNATURE-V3 raw-body HMAC signatures and add isolated HTTP/HMAC protocol contract tests
     ```

---

## 5. Branchler Arası Ortak Dosyalar ve Çakışma Önleme Notları

Aşağıdaki dosyalar birden fazla branch tarafından güncelleneceği için merge sırasına ve küçük rebase adımlarına dikkat edilmelidir:

| Ortak Dosya / Alan | Etkileyen Branchler | Önlem |
| :--- | :--- | :--- |
| `api/ErrorCode.java` | Branch 1, 2, 3, 4, 5, 6, 7 | Yeni enum değerlerini domain blokları altında sona ekleyin; çakışmalar tek satırlık basit merge olur. |
| `NotificationCategory.java` (`SUBSCRIPTION`) | Branch 4 (`#32`), Branch 6 (`#34`) | Branch 4'ü Branch 6'dan önce `development`'a merge edin (veya aynı enum sabitini koruyarak rebase yapın). |
| `security/SecurityConfig.java` | Branch 1 (`#22`), Branch 6 (`#33`) | Public katalog (`/billing/plans/**`) Branch 1'de, public webhook (`/webhooks/billing/**`) Branch 6'da whitelist edilir. |
| `SubscriptionPlanMapper` / Public Catalog DTO'ları | Branch 1 (`#22`, `#24`), Branch 5 (`#29`) | Branch 1 önce merge olduğu için `#29` sadece aktif otomatik indirim alanlarını ekler. |
| `database/index/*.sql` | Branch 1 (`#22`), Branch 3 (`#26`) | Ayrı SQL dosyaları kullanıldığı için çakışma olmaz; her biri Testcontainers şema hazırlığında doğrulanır. |

---

## 6. Her Branch / PR İçin Standart Doğrulama Kontrol Listesi

Her branch `development`'a PR açılmadan önce:
1. `./mvnw test-compile` sıfır hata ile geçmeli (`apps/backend/` içinden).
2. İlgili branch'in yeni birim ve Testcontainers integration testleri (`./mvnw test -Dtest=...`) yeşil olmalı.
3. Commit mesajları [`.github/git-commit-instructions.md`](../.github/git-commit-instructions.md) formatına uymalı ve ilgili GitHub ticket numarasını (`#XX`) içermeli.
4. PR açıklamasında kapanacak ticketlar `Closes #XX` şeklinde referanslanmalı; epik `#20` yalnızca Branch 7 (`#35`) tamamlandığında kapatılmalı.

---

## 7. Taahhüt (Commitment) ve İlerleme Takip Tablosu

| Durum | Faz / Branch | Ticket | Kısa Başlık | PR / Commit |
| :---: | :--- | :---: | :--- | :--- |
| [x] | Faz 0 (`development`) | `#21` | Testcontainers PostgreSQL + MockMvc Test Harness & Clock | `0269d0e`, `f86c7db` |
| [ ] | Faz 0 (`chore/backend/docs-and-architecture-guides`) | — | Docs, `AGENTS.md`, `GLOSSARY.md`, ADR-0001..0006, Plan | *Çalışma alanında hazır* |
| [ ] | Branch 1 (`feat/backend/subscription-catalog-and-policy`) | `#22` | Plan/Price Catalog, Public Catalog & Billing Port Skeleton | *Çalışma alanında hazır* |
| [ ] | Branch 1 (`feat/backend/subscription-catalog-and-policy`) | `#24` | Admin Plan Entitlement Configuration | — |
| [ ] | Branch 1 (`feat/backend/subscription-catalog-and-policy`) | `#25` | Admin Platform Billing Policy Configuration | — |
| [ ] | Branch 2 (`feat/backend/business-billing-profile`) | `#23` | Business Billing Profile Management (GİB e-Fatura) | — |
| [ ] | Branch 3 (`feat/backend/subscription-core-lifecycle`) | `#26` | Subscription Core Lifecycle, Onboarding & Free/Trial | — |
| [ ] | Branch 3 (`feat/backend/subscription-core-lifecycle`) | `#27` | Admin MANUAL Subscription Assignment & Oversight | — |
| [ ] | Branch 4 (`feat/backend/subscription-entitlements-and-quotas`) | `#28` | Effective Entitlement Resolution & Admin Override | — |
| [ ] | Branch 4 (`feat/backend/subscription-entitlements-and-quotas`) | `#30` | Soft-Lock & Active Capacity Enforcement | — |
| [ ] | Branch 4 (`feat/backend/subscription-entitlements-and-quotas`) | `#32` | Billing-Anchor Monthly Usage Quotas & SMS Fallback | — |
| [ ] | Branch 5 (`feat/backend/subscription-discounts-and-checkout`) | `#29` | Discount Management & Checkout Price Preview | — |
| [ ] | Branch 5 (`feat/backend/subscription-discounts-and-checkout`) | `#31` | Paid Subscription Checkout & Plan Changes | — |
| [ ] | Branch 6 (`feat/backend/billing-webhooks-invoices-and-dunning`) | `#33` | Billing Webhooks, Idempotent Inbox, Invoices & Revert | — |
| [ ] | Branch 6 (`feat/backend/billing-webhooks-invoices-and-dunning`) | `#34` | Dunning (PAST_DUE/Grace), Expiry & Lifecycle Alerts | — |
| [ ] | Branch 7 (`feat/backend/iyzico-billing-adapter`) | `#35` | Concrete iyzico Adapter & HTTP/HMAC Contract Tests | — |
