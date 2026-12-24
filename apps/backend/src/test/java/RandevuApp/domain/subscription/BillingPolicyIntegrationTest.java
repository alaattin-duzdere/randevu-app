package RandevuApp.domain.subscription;

import RandevuApp.support.AbstractIntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BillingPolicyIntegrationTest extends AbstractIntegrationTest {

    @BeforeEach
    @AfterEach
    void cleanBillingPolicyAndCatalogTables() {
        jdbcTemplate.execute("DELETE FROM billing_policies");
        jdbcTemplate.execute("DELETE FROM plan_entitlements");
        jdbcTemplate.execute("DELETE FROM plan_price_provider_mappings");
        jdbcTemplate.execute("DELETE FROM plan_prices");
        jdbcTemplate.execute("DELETE FROM subscription_plans");
    }

    @Test
    void adminReadsDefaultPolicyWhenNoRowPersistedYet() throws Exception {
        mockMvc.perform(get("/admin/billing/policy")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.defaultOnboardingPlanPriceId", nullValue()))
                .andExpect(jsonPath("$.fallbackPlanPriceId", nullValue()))
                .andExpect(jsonPath("$.gracePeriodDays", is(0)))
                .andExpect(jsonPath("$.trialEligibilityScope", is("PER_BUSINESS")))
                .andExpect(jsonPath("$.maxTrialsPerOwner", is(1)))
                .andExpect(jsonPath("$.activeBillingProvider", is("IYZICO")))
                .andExpect(jsonPath("$.updatedAt", nullValue()));

        Integer rowCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM billing_policies", Integer.class);
        assertThat(rowCount).isEqualTo(0);
    }

    @Test
    void adminUpdatesValidPolicyAndExplicitlyClearsNullablePlanPrices() throws Exception {
        Instant firstUpdateAt = Instant.parse("2026-08-01T09:30:00Z");
        testClock.setInstant(firstUpdateAt);

        long freePlanId = createDraftPlan("FREE_TIER", "Free Tier", 1, true);
        long freePriceId = createPrice(freePlanId, "MONTHLY", "TRY", "0.00", 0, false);
        publishPlan(freePlanId);

        long trialPlanId = createDraftPlan("TRIAL_STARTER", "Trial Starter", 2, true);
        long cardlessTrialPriceId = createPrice(trialPlanId, "MONTHLY", "TRY", "399.00", 14, false);
        publishPlan(trialPlanId);

        mockMvc.perform(put("/admin/billing/policy")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "defaultOnboardingPlanPriceId": %d,
                                  "fallbackPlanPriceId": %d,
                                  "gracePeriodDays": 7,
                                  "trialEligibilityScope": "PER_OWNER",
                                  "maxTrialsPerOwner": 3,
                                  "activeBillingProvider": "IYZICO"
                                }
                                """.formatted(cardlessTrialPriceId, freePriceId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.defaultOnboardingPlanPriceId", is((int) cardlessTrialPriceId)))
                .andExpect(jsonPath("$.fallbackPlanPriceId", is((int) freePriceId)))
                .andExpect(jsonPath("$.gracePeriodDays", is(7)))
                .andExpect(jsonPath("$.trialEligibilityScope", is("PER_OWNER")))
                .andExpect(jsonPath("$.maxTrialsPerOwner", is(3)))
                .andExpect(jsonPath("$.activeBillingProvider", is("IYZICO")))
                .andExpect(jsonPath("$.updatedAt", is(firstUpdateAt.toString())));

        mockMvc.perform(get("/admin/billing/policy")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.defaultOnboardingPlanPriceId", is((int) cardlessTrialPriceId)))
                .andExpect(jsonPath("$.fallbackPlanPriceId", is((int) freePriceId)))
                .andExpect(jsonPath("$.gracePeriodDays", is(7)))
                .andExpect(jsonPath("$.trialEligibilityScope", is("PER_OWNER")))
                .andExpect(jsonPath("$.maxTrialsPerOwner", is(3)))
                .andExpect(jsonPath("$.activeBillingProvider", is("IYZICO")))
                .andExpect(jsonPath("$.updatedAt", is(firstUpdateAt.toString())));

        Instant clearAt = Instant.parse("2026-08-02T14:00:00Z");
        testClock.setInstant(clearAt);

        mockMvc.perform(put("/admin/billing/policy")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "defaultOnboardingPlanPriceId": null,
                                  "fallbackPlanPriceId": null,
                                  "gracePeriodDays": 0,
                                  "trialEligibilityScope": "PER_BUSINESS",
                                  "maxTrialsPerOwner": 1,
                                  "activeBillingProvider": "INTERNAL"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.defaultOnboardingPlanPriceId", nullValue()))
                .andExpect(jsonPath("$.fallbackPlanPriceId", nullValue()))
                .andExpect(jsonPath("$.gracePeriodDays", is(0)))
                .andExpect(jsonPath("$.trialEligibilityScope", is("PER_BUSINESS")))
                .andExpect(jsonPath("$.maxTrialsPerOwner", is(1)))
                .andExpect(jsonPath("$.activeBillingProvider", is("INTERNAL")))
                .andExpect(jsonPath("$.updatedAt", is(clearAt.toString())));

        Integer rowCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM billing_policies", Integer.class);
        assertThat(rowCount).isEqualTo(1);
    }

    @Test
    void rejectsInvalidPlanPriceReferencesNegativeGracePeriodAndInvalidFields() throws Exception {
        long draftPlanId = createDraftPlan("DRAFT_FREE", "Draft Free", 1, true);
        long draftFreePriceId = createPrice(draftPlanId, "MONTHLY", "TRY", "0.00", 0, false);

        long archivedPlanId = createDraftPlan("ARCHIVED_FREE", "Archived Free", 2, true);
        long archivedFreePriceId = createPrice(archivedPlanId, "MONTHLY", "TRY", "0.00", 0, false);
        publishPlan(archivedPlanId);
        archivePlan(archivedPlanId);

        long publishedPlanId = createDraftPlan("PUBLISHED_MIX", "Published Mix", 3, true);
        long inactiveFreePriceId = createPrice(publishedPlanId, "MONTHLY", "TRY", "0.00", 0, false);
        long paidNoTrialPriceId = createPrice(publishedPlanId, "MONTHLY", "TRY", "499.00", 0, false);
        long cardBackedTrialPriceId = createPrice(publishedPlanId, "YEARLY", "TRY", "4990.00", 14, true);
        publishPlan(publishedPlanId);
        deactivatePrice(publishedPlanId, inactiveFreePriceId);

        // Non-existent PlanPrice ID -> 404
        mockMvc.perform(put("/admin/billing/policy")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "defaultOnboardingPlanPriceId": 999999,
                                  "fallbackPlanPriceId": null,
                                  "gracePeriodDays": 0,
                                  "trialEligibilityScope": "PER_BUSINESS",
                                  "maxTrialsPerOwner": 1,
                                  "activeBillingProvider": "IYZICO"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code", is("E404-RES")));

        mockMvc.perform(put("/admin/billing/policy")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "defaultOnboardingPlanPriceId": null,
                                  "fallbackPlanPriceId": 999999,
                                  "gracePeriodDays": 0,
                                  "trialEligibilityScope": "PER_BUSINESS",
                                  "maxTrialsPerOwner": 1,
                                  "activeBillingProvider": "IYZICO"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code", is("E404-RES")));

        // Ineligible PlanPrice references rejected for both onboarding and fallback
        for (long invalidPriceId : new long[]{
                draftFreePriceId,
                archivedFreePriceId,
                inactiveFreePriceId,
                paidNoTrialPriceId,
                cardBackedTrialPriceId
        }) {
            mockMvc.perform(put("/admin/billing/policy")
                            .with(user("admin").roles("ADMIN"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "defaultOnboardingPlanPriceId": %d,
                                      "fallbackPlanPriceId": null,
                                      "gracePeriodDays": 0,
                                      "trialEligibilityScope": "PER_BUSINESS",
                                      "maxTrialsPerOwner": 1,
                                      "activeBillingProvider": "IYZICO"
                                    }
                                    """.formatted(invalidPriceId)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code", is("E400-GEN")));

            mockMvc.perform(put("/admin/billing/policy")
                            .with(user("admin").roles("ADMIN"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "defaultOnboardingPlanPriceId": null,
                                      "fallbackPlanPriceId": %d,
                                      "gracePeriodDays": 0,
                                      "trialEligibilityScope": "PER_BUSINESS",
                                      "maxTrialsPerOwner": 1,
                                      "activeBillingProvider": "IYZICO"
                                    }
                                    """.formatted(invalidPriceId)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code", is("E400-GEN")));
        }

        // Negative gracePeriodDays -> 400 E400-GEN
        mockMvc.perform(put("/admin/billing/policy")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "defaultOnboardingPlanPriceId": null,
                                  "fallbackPlanPriceId": null,
                                  "gracePeriodDays": -1,
                                  "trialEligibilityScope": "PER_BUSINESS",
                                  "maxTrialsPerOwner": 1,
                                  "activeBillingProvider": "IYZICO"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        // maxTrialsPerOwner < 1 -> 400 E400-GEN
        mockMvc.perform(put("/admin/billing/policy")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "defaultOnboardingPlanPriceId": null,
                                  "fallbackPlanPriceId": null,
                                  "gracePeriodDays": 3,
                                  "trialEligibilityScope": "PER_OWNER",
                                  "maxTrialsPerOwner": 0,
                                  "activeBillingProvider": "IYZICO"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        // Unregistered BillingProvider -> 400 E400-GEN
        mockMvc.perform(put("/admin/billing/policy")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "defaultOnboardingPlanPriceId": null,
                                  "fallbackPlanPriceId": null,
                                  "gracePeriodDays": 3,
                                  "trialEligibilityScope": "PER_BUSINESS",
                                  "maxTrialsPerOwner": 1,
                                  "activeBillingProvider": "PADDLE"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        // Missing required fields -> 400 E400-GEN
        mockMvc.perform(put("/admin/billing/policy")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "defaultOnboardingPlanPriceId": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        // Unknown trialEligibilityScope enum -> 400 E400-BAD
        mockMvc.perform(put("/admin/billing/policy")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "defaultOnboardingPlanPriceId": null,
                                  "fallbackPlanPriceId": null,
                                  "gracePeriodDays": 0,
                                  "trialEligibilityScope": "PER_ACCOUNT",
                                  "maxTrialsPerOwner": 1,
                                  "activeBillingProvider": "IYZICO"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-BAD")));
    }

    @Test
    void planPublishSynchronizationResolvesTargetProviderFromBillingPolicy() throws Exception {
        // Switch active provider to INTERNAL via BillingPolicy (overriding test property default IYZICO)
        mockMvc.perform(put("/admin/billing/policy")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "defaultOnboardingPlanPriceId": null,
                                  "fallbackPlanPriceId": null,
                                  "gracePeriodDays": 0,
                                  "trialEligibilityScope": "PER_BUSINESS",
                                  "maxTrialsPerOwner": 1,
                                  "activeBillingProvider": "INTERNAL"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeBillingProvider", is("INTERNAL")));

        long localPublishedPlanId = createDraftPlan("LOCAL_PAID", "Local Paid", 1, true);
        createPrice(localPublishedPlanId, "MONTHLY", "TRY", "299.00", 0, false);
        publishPlan(localPublishedPlanId);

        assertThat(fakeBillingPort.getSyncCallCount()).isEqualTo(0);
        Integer mappingsUnderInternal = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM plan_price_provider_mappings",
                Integer.class
        );
        assertThat(mappingsUnderInternal).isEqualTo(0);

        // Switch active provider back to IYZICO via BillingPolicy
        mockMvc.perform(put("/admin/billing/policy")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "defaultOnboardingPlanPriceId": null,
                                  "fallbackPlanPriceId": null,
                                  "gracePeriodDays": 5,
                                  "trialEligibilityScope": "PER_OWNER",
                                  "maxTrialsPerOwner": 2,
                                  "activeBillingProvider": "IYZICO"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeBillingProvider", is("IYZICO")));

        long externalPublishedPlanId = createDraftPlan("EXTERNAL_PAID", "External Paid", 2, true);
        long externalPaidPriceId = createPrice(externalPublishedPlanId, "MONTHLY", "TRY", "599.00", 0, false);
        publishPlan(externalPublishedPlanId);

        assertThat(fakeBillingPort.getSyncCallCount()).isEqualTo(1);
        assertThat(fakeBillingPort.getSyncCalls().getFirst().planPriceId()).isEqualTo(externalPaidPriceId);
        Integer mappingsUnderIyzico = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM plan_price_provider_mappings WHERE plan_price_id = ? AND billing_provider = 'IYZICO'",
                Integer.class,
                externalPaidPriceId
        );
        assertThat(mappingsUnderIyzico).isEqualTo(1);
    }

    @Test
    void enforcesAdminRoleAuthorizationOnBillingPolicyEndpoints() throws Exception {
        String payload = """
                {
                  "defaultOnboardingPlanPriceId": null,
                  "fallbackPlanPriceId": null,
                  "gracePeriodDays": 3,
                  "trialEligibilityScope": "PER_BUSINESS",
                  "maxTrialsPerOwner": 1,
                  "activeBillingProvider": "INTERNAL"
                }
                """;

        // Unauthenticated -> 401
        mockMvc.perform(get("/admin/billing/policy"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(put("/admin/billing/policy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized());

        // BUSINESS_OWNER -> 403
        mockMvc.perform(get("/admin/billing/policy")
                        .with(user("owner").roles("BUSINESS_OWNER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/admin/billing/policy")
                        .with(user("owner").roles("BUSINESS_OWNER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden());

        // USER -> 403
        mockMvc.perform(get("/admin/billing/policy")
                        .with(user("customer").roles("USER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/admin/billing/policy")
                        .with(user("customer").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden());
    }

    private long createDraftPlan(String code, String name, int displayOrder, boolean isPublic) throws Exception {
        MvcResult result = mockMvc.perform(post("/admin/billing/plans")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "%s",
                                  "name": "%s",
                                  "displayOrder": %d,
                                  "isPublic": %s
                                }
                                """.formatted(code, name, displayOrder, isPublic)))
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

    private void publishPlan(long planId) throws Exception {
        mockMvc.perform(post("/admin/billing/plans/{planId}/publish", planId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("PUBLISHED")));
    }

    private void archivePlan(long planId) throws Exception {
        mockMvc.perform(post("/admin/billing/plans/{planId}/archive", planId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ARCHIVED")));
    }

    private void deactivatePrice(long planId, long priceId) throws Exception {
        mockMvc.perform(post("/admin/billing/plans/{planId}/prices/{priceId}/deactivate", planId, priceId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active", is(false)));
    }
}
