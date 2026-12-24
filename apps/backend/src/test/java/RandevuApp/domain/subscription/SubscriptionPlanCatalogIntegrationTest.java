package RandevuApp.domain.subscription;

import RandevuApp.support.AbstractIntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SubscriptionPlanCatalogIntegrationTest extends AbstractIntegrationTest {

    @BeforeEach
    void cleanCatalogTables() {
        jdbcTemplate.execute("DELETE FROM plan_entitlements");
        jdbcTemplate.execute("DELETE FROM plan_price_provider_mappings");
        jdbcTemplate.execute("DELETE FROM plan_prices");
        jdbcTemplate.execute("DELETE FROM subscription_plans");
    }

    @Test
    void adminCanCreateGetListAndUpdateDraftSubscriptionPlans() throws Exception {
        MvcResult createResult = mockMvc.perform(post("/admin/billing/plans")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "starter",
                                  "name": "Starter Plan",
                                  "description": "Entry tier for solo shops",
                                  "displayOrder": 1,
                                  "isPublic": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code", is("STARTER")))
                .andExpect(jsonPath("$.name", is("Starter Plan")))
                .andExpect(jsonPath("$.description", is("Entry tier for solo shops")))
                .andExpect(jsonPath("$.status", is("DRAFT")))
                .andExpect(jsonPath("$.displayOrder", is(1)))
                .andExpect(jsonPath("$.isPublic", is(true)))
                .andReturn();

        Number planId = JsonPath.read(createResult.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(post("/admin/billing/plans")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "STARTER",
                                  "name": "Duplicate Starter",
                                  "displayOrder": 2,
                                  "isPublic": true
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code", is("E409-CON")));

        mockMvc.perform(put("/admin/billing/plans/{planId}", planId.longValue())
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "starter_v2",
                                  "name": "Starter Plus",
                                  "description": "Updated draft description",
                                  "displayOrder": 3,
                                  "isPublic": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("STARTER_V2")))
                .andExpect(jsonPath("$.name", is("Starter Plus")))
                .andExpect(jsonPath("$.description", is("Updated draft description")))
                .andExpect(jsonPath("$.displayOrder", is(3)))
                .andExpect(jsonPath("$.isPublic", is(false)))
                .andExpect(jsonPath("$.status", is("DRAFT")));

        mockMvc.perform(get("/admin/billing/plans/{planId}", planId.longValue())
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("STARTER_V2")))
                .andExpect(jsonPath("$.name", is("Starter Plus")));

        mockMvc.perform(get("/admin/billing/plans")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].code", is("STARTER_V2")));
    }

    @Test
    void enforcesAdminRoleAuthorizationOnAdminPlanEndpoints() throws Exception {
        String payload = """
                {
                  "code": "pro",
                  "name": "Pro Plan",
                  "displayOrder": 1,
                  "isPublic": true
                }
                """;

        mockMvc.perform(post("/admin/billing/plans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/admin/billing/plans")
                        .with(user("owner").roles("BUSINESS_OWNER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/admin/billing/plans")
                        .with(user("customer").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanManageDraftPlanPricesWithDefaultTryCurrencyValidationAndDeactivation() throws Exception {
        MvcResult createPlan = mockMvc.perform(post("/admin/billing/plans")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "growth",
                                  "name": "Growth Plan",
                                  "displayOrder": 2,
                                  "isPublic": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long planId = ((Number) JsonPath.read(createPlan.getResponse().getContentAsString(), "$.id")).longValue();

        MvcResult createMonthly = mockMvc.perform(post("/admin/billing/plans/{planId}/prices", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "billingInterval": "MONTHLY",
                                  "amount": 499.90,
                                  "trialDays": 14,
                                  "trialRequiresPaymentMethod": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.billingInterval", is("MONTHLY")))
                .andExpect(jsonPath("$.currency", is("TRY")))
                .andExpect(jsonPath("$.amount", is(499.90)))
                .andExpect(jsonPath("$.trialDays", is(14)))
                .andExpect(jsonPath("$.trialRequiresPaymentMethod", is(true)))
                .andExpect(jsonPath("$.active", is(true)))
                .andReturn();
        long monthlyPriceId = ((Number) JsonPath.read(createMonthly.getResponse().getContentAsString(), "$.id")).longValue();

        mockMvc.perform(post("/admin/billing/plans/{planId}/prices", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "billingInterval": "YEARLY",
                                  "currency": "usd",
                                  "amount": 0,
                                  "trialDays": 0,
                                  "trialRequiresPaymentMethod": false
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currency", is("USD")))
                .andExpect(jsonPath("$.amount", is(0.0)));

        mockMvc.perform(post("/admin/billing/plans/{planId}/prices", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "billingInterval": "MONTHLY",
                                  "amount": -10.00
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        mockMvc.perform(post("/admin/billing/plans/{planId}/prices", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "billingInterval": "MONTHLY",
                                  "currency": "ZZZ",
                                  "amount": 100.00
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        mockMvc.perform(post("/admin/billing/plans/{planId}/prices", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "billingInterval": "MONTHLY",
                                  "amount": 100.00,
                                  "trialDays": -1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        mockMvc.perform(put("/admin/billing/plans/{planId}/prices/{priceId}", planId, monthlyPriceId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "currency": "   "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        mockMvc.perform(put("/admin/billing/plans/{planId}", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "   "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        mockMvc.perform(put("/admin/billing/plans/{planId}/prices/{priceId}", planId, monthlyPriceId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "amount": 549.00,
                                  "trialDays": 7
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount", is(549.0)))
                .andExpect(jsonPath("$.trialDays", is(7)));

        mockMvc.perform(post("/admin/billing/plans/{planId}/prices/{priceId}/deactivate", planId, monthlyPriceId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active", is(false)));

        mockMvc.perform(get("/admin/billing/plans/{planId}", planId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prices", hasSize(2)));
    }

    @Test
    void publishSyncsActivePaidPricesToActiveProviderAndPublishesZeroPriceLocally() throws Exception {
        Instant syncedAt = Instant.parse("2026-06-01T12:00:00Z");
        testClock.setInstant(syncedAt);

        long planId = createDraftPlan("FREEMIUM_MIX", "Freemium Mix", 1, true);
        long paidPriceId = createPrice(planId, "MONTHLY", "TRY", "399.00", 14, true);
        long freePriceId = createPrice(planId, "MONTHLY", "TRY", "0.00", 0, false);
        long inactivePaidPriceId = createPrice(planId, "YEARLY", "TRY", "3990.00", 0, false);

        mockMvc.perform(post("/admin/billing/plans/{planId}/prices/{priceId}/deactivate", planId, inactivePaidPriceId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());

        mockMvc.perform(post("/admin/billing/plans/{planId}/publish", planId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("PUBLISHED")))
                .andExpect(jsonPath("$.prices", hasSize(3)));

        assertThat(fakeBillingPort.getSyncCallCount()).isEqualTo(1);
        assertThat(fakeBillingPort.getSyncCalls().getFirst().planPriceId()).isEqualTo(paidPriceId);

        Integer paidMappingCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM plan_price_provider_mappings WHERE plan_price_id = ? AND billing_provider = 'IYZICO'",
                Integer.class,
                paidPriceId
        );
        Integer freeMappingCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM plan_price_provider_mappings WHERE plan_price_id = ?",
                Integer.class,
                freePriceId
        );
        Integer inactiveMappingCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM plan_price_provider_mappings WHERE plan_price_id = ?",
                Integer.class,
                inactivePaidPriceId
        );
        Boolean basePartialIndexExists = jdbcTemplate.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM pg_indexes WHERE schemaname = 'public' AND indexname = 'idx_plan_price_provider_mapping_base')",
                Boolean.class
        );

        assertThat(paidMappingCount).isEqualTo(1);
        assertThat(freeMappingCount).isEqualTo(0);
        assertThat(inactiveMappingCount).isEqualTo(0);
        assertThat(basePartialIndexExists).isTrue();
    }

    @Test
    void publishRollsBackToDraftOnProviderFailureAndRemainsIdempotentOnSuccess() throws Exception {
        long planId = createDraftPlan("SCALE", "Scale Plan", 2, true);
        long monthlyPriceId = createPrice(planId, "MONTHLY", "TRY", "799.00", 0, false);
        long yearlyPriceId = createPrice(planId, "YEARLY", "TRY", "7990.00", 0, false);

        fakeBillingPort.failSyncForPlanPriceId(yearlyPriceId);

        mockMvc.perform(post("/admin/billing/plans/{planId}/publish", planId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code", is("E502-BILLING")));

        mockMvc.perform(get("/admin/billing/plans/{planId}", planId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("DRAFT")));

        Integer mappingCountAfterFailure = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM plan_price_provider_mappings",
                Integer.class
        );
        assertThat(mappingCountAfterFailure).isEqualTo(0);

        fakeBillingPort.clearFailures();

        mockMvc.perform(post("/admin/billing/plans/{planId}/publish", planId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("PUBLISHED")));

        int syncCallsAfterFirstPublish = fakeBillingPort.getSyncCallCount();
        Integer mappingCountAfterPublish = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM plan_price_provider_mappings WHERE plan_price_id IN (?, ?)",
                Integer.class,
                monthlyPriceId,
                yearlyPriceId
        );
        assertThat(mappingCountAfterPublish).isEqualTo(2);

        // Re-publishing an already published plan is idempotent: zero extra provider calls, zero duplicate mappings
        mockMvc.perform(post("/admin/billing/plans/{planId}/publish", planId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("PUBLISHED")));

        assertThat(fakeBillingPort.getSyncCallCount()).isEqualTo(syncCallsAfterFirstPublish);
        assertThat(fakeBillingPort.getSyncCalls())
                .filteredOn(call -> call.planPriceId().equals(monthlyPriceId))
                .extracting(call -> call.idempotencyKey())
                .containsOnly("plan-price-sync:IYZICO:" + monthlyPriceId + ":base");
        Integer mappingCountAfterSecondPublish = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM plan_price_provider_mappings",
                Integer.class
        );
        assertThat(mappingCountAfterSecondPublish).isEqualTo(2);
    }

    @Test
    void rejectsPublishedPriceMutationSupportsVersioningAndArchivesPublishedPlan() throws Exception {
        long planId = createDraftPlan("PRO_TIER", "Pro Tier", 1, true);
        long originalPriceId = createPrice(planId, "MONTHLY", "TRY", "499.00", 7, true);

        mockMvc.perform(post("/admin/billing/plans/{planId}/publish", planId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("PUBLISHED")));

        mockMvc.perform(put("/admin/billing/plans/{planId}/prices/{priceId}", planId, originalPriceId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "amount": 599.00
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code", is("E409-PRICE-IMMUTABLE")));

        mockMvc.perform(put("/admin/billing/plans/{planId}/prices/{priceId}", planId, originalPriceId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "billingInterval": "YEARLY"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code", is("E409-PRICE-IMMUTABLE")));

        mockMvc.perform(put("/admin/billing/plans/{planId}/prices/{priceId}", planId, originalPriceId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "currency": "USD"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code", is("E409-PRICE-IMMUTABLE")));

        mockMvc.perform(put("/admin/billing/plans/{planId}", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "PRO_RENAMED"
                                }
                                """))
                .andExpect(status().isConflict());

        // Price versioning: deactivate old price and create new paid version (synced automatically)
        mockMvc.perform(post("/admin/billing/plans/{planId}/prices/{priceId}/deactivate", planId, originalPriceId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active", is(false)));

        // Deactivated published price cannot be reactivated
        mockMvc.perform(put("/admin/billing/plans/{planId}/prices/{priceId}", planId, originalPriceId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "active": true
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code", is("E409-PRICE-IMMUTABLE")));

        long newVersionPriceId = createPrice(planId, "MONTHLY", "TRY", "599.00", 7, true);
        Integer newVersionMappingCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM plan_price_provider_mappings WHERE plan_price_id = ? AND billing_provider = 'IYZICO'",
                Integer.class,
                newVersionPriceId
        );
        assertThat(newVersionMappingCount).isEqualTo(1);

        // Archive: PUBLISHED -> ARCHIVED
        mockMvc.perform(post("/admin/billing/plans/{planId}/archive", planId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ARCHIVED")));

        // Admin status filter returns archived plan under ARCHIVED and excludes it from PUBLISHED
        mockMvc.perform(get("/admin/billing/plans")
                        .param("status", "ARCHIVED")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].code", is("PRO_TIER")));

        mockMvc.perform(get("/admin/billing/plans")
                        .param("status", "PUBLISHED")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Archived plan remains readable for historical reference via Admin GET
        mockMvc.perform(get("/admin/billing/plans/{planId}", planId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ARCHIVED")))
                .andExpect(jsonPath("$.prices", hasSize(2)));

        // Archived plan rejects further edits or re-publish
        mockMvc.perform(put("/admin/billing/plans/{planId}", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Mutated Archived"
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/admin/billing/plans/{planId}/publish", planId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isConflict());
    }

    @Test
    void zeroPriceOnlyPlanPublishesLocallyEvenWhenExternalProviderIsUnavailable() throws Exception {
        long planId = createDraftPlan("FREE_FOREVER", "Free Plan", 0, true);
        createPrice(planId, "MONTHLY", "TRY", "0.00", 0, false);

        fakeBillingPort.failAllSyncs("Simulated external outage");

        mockMvc.perform(post("/admin/billing/plans/{planId}/publish", planId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("PUBLISHED")));

        assertThat(fakeBillingPort.getSyncCallCount()).isEqualTo(0);
    }

    @Test
    void rejectsPublishingPlanWithoutActivePricesAndRejectsArchivingDraftPlan() throws Exception {
        long emptyDraftPlanId = createDraftPlan("EMPTY_PLAN", "Empty Plan", 1, true);

        mockMvc.perform(post("/admin/billing/plans/{planId}/publish", emptyDraftPlanId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/admin/billing/plans/{planId}/archive", emptyDraftPlanId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isConflict());
    }

    @Test
    void publicCatalogReturnsOnlyPublishedPublicPlansWithActivePricesAndKeepsArchivedReadableById() throws Exception {
        long publicPlanA = createDraftPlan("PLAN_A", "Plan A", 2, true);
        long activePaidPriceA = createPrice(publicPlanA, "MONTHLY", "TRY", "499.00", 14, true);
        long inactivePriceA = createPrice(publicPlanA, "YEARLY", "TRY", "4990.00", 0, false);
        long activeFreePriceA = createPrice(publicPlanA, "MONTHLY", "TRY", "0.00", 0, false);
        mockMvc.perform(post("/admin/billing/plans/{planId}/prices/{priceId}/deactivate", publicPlanA, inactivePriceA)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(post("/admin/billing/plans/{planId}/publish", publicPlanA)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());

        long publicPlanB = createDraftPlan("PLAN_B", "Plan B", 1, true);
        long planBPriceId = createPrice(publicPlanB, "MONTHLY", "TRY", "199.00", 0, false);
        mockMvc.perform(post("/admin/billing/plans/{planId}/publish", publicPlanB)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());

        long privatePlan = createDraftPlan("ENTERPRISE_PRIVATE", "Enterprise Private", 0, false);
        createPrice(privatePlan, "YEARLY", "USD", "2400.00", 0, false);
        mockMvc.perform(post("/admin/billing/plans/{planId}/publish", privatePlan)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());

        long draftPlan = createDraftPlan("UPCOMING_DRAFT", "Upcoming Draft", 0, true);
        createPrice(draftPlan, "MONTHLY", "TRY", "299.00", 0, false);

        long archivedPlan = createDraftPlan("LEGACY_ARCHIVED", "Legacy Archived", 0, true);
        createPrice(archivedPlan, "MONTHLY", "TRY", "99.00", 0, false);
        mockMvc.perform(post("/admin/billing/plans/{planId}/publish", archivedPlan)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(post("/admin/billing/plans/{planId}/archive", archivedPlan)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());

        // Anonymous public caller sees only published public plans ordered by displayOrder, with active prices only
        mockMvc.perform(get("/billing/plans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].code", is("PLAN_B")))
                .andExpect(jsonPath("$[0].prices", hasSize(1)))
                .andExpect(jsonPath("$[1].code", is("PLAN_A")))
                .andExpect(jsonPath("$[1].prices", hasSize(2)))
                .andExpect(jsonPath("$[1].prices[0].id", is((int) activePaidPriceA)))
                .andExpect(jsonPath("$[1].prices[1].id", is((int) activeFreePriceA)));

        // Authenticated business owner also accesses the same public catalog
        mockMvc.perform(get("/billing/plans")
                        .with(user("owner").roles("BUSINESS_OWNER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        // Archived public plan disappears from listing but remains readable by ID for historical reference
        mockMvc.perform(get("/billing/plans/{planId}", archivedPlan))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("LEGACY_ARCHIVED")))
                .andExpect(jsonPath("$.status", is("ARCHIVED")));

        // Draft and private plans are not exposed on public single-plan lookup
        mockMvc.perform(get("/billing/plans/{planId}", draftPlan))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/billing/plans/{planId}", privatePlan))
                .andExpect(status().isNotFound());

        // Deactivating all prices on a published plan removes it from the public new-signup listing
        mockMvc.perform(post("/admin/billing/plans/{planId}/prices/{priceId}/deactivate", publicPlanB, planBPriceId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/billing/plans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].code", is("PLAN_A")));
    }

    private long createDraftPlan(String code, String name, int displayOrder, boolean isPublic) throws Exception {
        MvcResult result = mockMvc.perform(post("/admin/billing/plans")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "%s",
                                  "name": "%s",
                                  "description": "Description for %s",
                                  "displayOrder": %d,
                                  "isPublic": %s
                                }
                                """.formatted(code, name, code, displayOrder, isPublic)))
                .andExpect(status().isCreated())
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private long createPrice(
            long planId,
            String billingInterval,
            String currency,
            String amount,
            int trialDays,
            boolean trialRequiresPaymentMethod
    ) throws Exception {
        MvcResult result = mockMvc.perform(post("/admin/billing/plans/{planId}/prices", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "billingInterval": "%s",
                                  "currency": "%s",
                                  "amount": %s,
                                  "trialDays": %d,
                                  "trialRequiresPaymentMethod": %s
                                }
                                """.formatted(billingInterval, currency, amount, trialDays, trialRequiresPaymentMethod)))
                .andExpect(status().isCreated())
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }
}
