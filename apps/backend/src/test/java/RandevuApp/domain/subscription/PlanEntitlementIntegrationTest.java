package RandevuApp.domain.subscription;

import RandevuApp.support.AbstractIntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PlanEntitlementIntegrationTest extends AbstractIntegrationTest {

    @BeforeEach
    void cleanCatalogTables() {
        jdbcTemplate.execute("DELETE FROM plan_entitlements");
        jdbcTemplate.execute("DELETE FROM plan_price_provider_mappings");
        jdbcTemplate.execute("DELETE FROM plan_prices");
        jdbcTemplate.execute("DELETE FROM subscription_plans");
    }

    @Test
    void adminCanCrudEntitlementsOnDraftPlanAndEnforcesUniquenessPerPlanAndKey() throws Exception {
        long planId = createDraftPlan("starter", "Starter Plan", 1, true);
        long otherPlanId = createDraftPlan("growth", "Growth Plan", 2, true);

        MvcResult maxStaffResult = mockMvc.perform(post("/admin/billing/plans/{planId}/entitlements", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entitlementKey": "MAX_STAFF",
                                  "limitValue": 5,
                                  "unlimited": false,
                                  "enabled": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.planId", is((int) planId)))
                .andExpect(jsonPath("$.entitlementKey", is("MAX_STAFF")))
                .andExpect(jsonPath("$.valueType", is("CAPACITY")))
                .andExpect(jsonPath("$.limitValue", is(5)))
                .andExpect(jsonPath("$.unlimited", is(false)))
                .andExpect(jsonPath("$.enabled", is(true)))
                .andReturn();
        long maxStaffId = ((Number) JsonPath.read(maxStaffResult.getResponse().getContentAsString(), "$.id")).longValue();

        mockMvc.perform(post("/admin/billing/plans/{planId}/entitlements", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entitlementKey": "MAX_SERVICE_OFFERINGS",
                                  "unlimited": true,
                                  "enabled": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.entitlementKey", is("MAX_SERVICE_OFFERINGS")))
                .andExpect(jsonPath("$.valueType", is("CAPACITY")))
                .andExpect(jsonPath("$.limitValue", nullValue()))
                .andExpect(jsonPath("$.unlimited", is(true)))
                .andExpect(jsonPath("$.enabled", is(true)));

        MvcResult smsResult = mockMvc.perform(post("/admin/billing/plans/{planId}/entitlements", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entitlementKey": "MONTHLY_REMINDER_SMS",
                                  "unlimited": false,
                                  "enabled": false
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.entitlementKey", is("MONTHLY_REMINDER_SMS")))
                .andExpect(jsonPath("$.valueType", is("PERIODIC_QUOTA")))
                .andExpect(jsonPath("$.limitValue", nullValue()))
                .andExpect(jsonPath("$.unlimited", is(false)))
                .andExpect(jsonPath("$.enabled", is(false)))
                .andReturn();
        long smsId = ((Number) JsonPath.read(smsResult.getResponse().getContentAsString(), "$.id")).longValue();

        mockMvc.perform(post("/admin/billing/plans/{planId}/entitlements", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entitlementKey": "MONTHLY_APPOINTMENTS",
                                  "limitValue": 250
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.entitlementKey", is("MONTHLY_APPOINTMENTS")))
                .andExpect(jsonPath("$.limitValue", is(250)))
                .andExpect(jsonPath("$.unlimited", is(false)))
                .andExpect(jsonPath("$.enabled", is(true)));

        // Duplicate key on same plan is rejected with 409 Conflict
        mockMvc.perform(post("/admin/billing/plans/{planId}/entitlements", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entitlementKey": "MAX_STAFF",
                                  "limitValue": 10
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code", is("E409-CON")));

        // Same key on a different plan is allowed
        mockMvc.perform(post("/admin/billing/plans/{planId}/entitlements", otherPlanId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entitlementKey": "MAX_STAFF",
                                  "limitValue": 20
                                }
                                """))
                .andExpect(status().isCreated());

        // Update entitlement on DRAFT plan
        mockMvc.perform(put("/admin/billing/plans/{planId}/entitlements/{entitlementId}", planId, maxStaffId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "limitValue": 8,
                                  "unlimited": false,
                                  "enabled": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.limitValue", is(8)));

        // Mismatched planId/entitlementId returns 404
        mockMvc.perform(put("/admin/billing/plans/{planId}/entitlements/{entitlementId}", otherPlanId, maxStaffId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "limitValue": 8,
                                  "unlimited": false,
                                  "enabled": true
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code", is("E404-RES")));

        // Soft-delete entitlement: row stays in DB with is_deleted = true and same key can be re-added cleanly
        mockMvc.perform(delete("/admin/billing/plans/{planId}/entitlements/{entitlementId}", planId, smsId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isNoContent());

        Boolean deletedFlag = jdbcTemplate.queryForObject(
                "SELECT is_deleted FROM plan_entitlements WHERE id = ?",
                Boolean.class,
                smsId
        );
        assertThat(deletedFlag).isTrue();

        mockMvc.perform(get("/admin/billing/plans/{planId}", planId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entitlements", hasSize(3)));

        mockMvc.perform(post("/admin/billing/plans/{planId}/entitlements", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entitlementKey": "MONTHLY_REMINDER_SMS",
                                  "limitValue": 50,
                                  "unlimited": false,
                                  "enabled": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.limitValue", is(50)));

        // Verify PostgreSQL partial unique index exists and rejects duplicate active rows at DB level
        Integer indexCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM pg_indexes WHERE indexname = 'idx_plan_entitlement_plan_key_active'",
                Integer.class
        );
        assertThat(indexCount).isEqualTo(1);

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO plan_entitlements (plan_id, entitlement_key, limit_value, unlimited, enabled, is_deleted, created_at, updated_at)
                VALUES (?, 'MAX_STAFF', 99, false, true, false, NOW(), NOW())
                """,
                planId
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void supportsLiveEntitlementEditsOnPublishedPlanSurfacesInCatalogsAndBlocksArchivedMutations() throws Exception {
        long planId = createDraftPlan("pro", "Pro Plan", 1, true);
        addFreeMonthlyPrice(planId);

        MvcResult staffResult = mockMvc.perform(post("/admin/billing/plans/{planId}/entitlements", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entitlementKey": "MAX_STAFF",
                                  "limitValue": 3,
                                  "unlimited": false,
                                  "enabled": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long staffEntitlementId = ((Number) JsonPath.read(staffResult.getResponse().getContentAsString(), "$.id")).longValue();

        mockMvc.perform(post("/admin/billing/plans/{planId}/publish", planId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("PUBLISHED")))
                .andExpect(jsonPath("$.entitlements", hasSize(1)))
                .andExpect(jsonPath("$.entitlements[0].entitlementKey", is("MAX_STAFF")))
                .andExpect(jsonPath("$.entitlements[0].limitValue", is(3)));

        // Public catalog list & detail include entitlements
        mockMvc.perform(get("/billing/plans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].entitlements", hasSize(1)))
                .andExpect(jsonPath("$[0].entitlements[0].entitlementKey", is("MAX_STAFF")))
                .andExpect(jsonPath("$[0].entitlements[0].limitValue", is(3)))
                .andExpect(jsonPath("$[0].entitlements[0].unlimited", is(false)))
                .andExpect(jsonPath("$[0].entitlements[0].enabled", is(true)));

        // Live-add, live-update, and live-remove on PUBLISHED plan (ADR-0006)
        MvcResult smsResult = mockMvc.perform(post("/admin/billing/plans/{planId}/entitlements", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entitlementKey": "MONTHLY_REMINDER_SMS",
                                  "limitValue": 100,
                                  "unlimited": false,
                                  "enabled": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long smsEntitlementId = ((Number) JsonPath.read(smsResult.getResponse().getContentAsString(), "$.id")).longValue();

        mockMvc.perform(put("/admin/billing/plans/{planId}/entitlements/{entitlementId}", planId, staffEntitlementId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "limitValue": null,
                                  "unlimited": true,
                                  "enabled": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.limitValue", nullValue()))
                .andExpect(jsonPath("$.unlimited", is(true)))
                .andExpect(jsonPath("$.enabled", is(true)));

        mockMvc.perform(get("/billing/plans/{planId}", planId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entitlements", hasSize(2)))
                .andExpect(jsonPath("$.entitlements[*].entitlementKey", hasItem("MAX_STAFF")))
                .andExpect(jsonPath("$.entitlements[*].entitlementKey", hasItem("MONTHLY_REMINDER_SMS")))
                .andExpect(jsonPath("$.entitlements[?(@.entitlementKey == 'MAX_STAFF')].unlimited", hasItem(true)));

        mockMvc.perform(delete("/admin/billing/plans/{planId}/entitlements/{entitlementId}", planId, smsEntitlementId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/admin/billing/plans")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].entitlements", hasSize(1)))
                .andExpect(jsonPath("$[0].entitlements[0].entitlementKey", is("MAX_STAFF")))
                .andExpect(jsonPath("$[0].entitlements[0].unlimited", is(true)));

        // Public catalog list & detail also reflect the live removal immediately
        mockMvc.perform(get("/billing/plans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].entitlements", hasSize(1)))
                .andExpect(jsonPath("$[0].entitlements[0].entitlementKey", is("MAX_STAFF")))
                .andExpect(jsonPath("$[0].entitlements[0].unlimited", is(true)));

        mockMvc.perform(get("/billing/plans/{planId}", planId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entitlements", hasSize(1)))
                .andExpect(jsonPath("$.entitlements[0].entitlementKey", is("MAX_STAFF")));

        // Archive plan -> entitlement mutations are rejected with 409 Conflict
        mockMvc.perform(post("/admin/billing/plans/{planId}/archive", planId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ARCHIVED")));

        mockMvc.perform(post("/admin/billing/plans/{planId}/entitlements", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entitlementKey": "MONTHLY_APPOINTMENTS",
                                  "limitValue": 500
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code", is("E409-CON")));

        mockMvc.perform(put("/admin/billing/plans/{planId}/entitlements/{entitlementId}", planId, staffEntitlementId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "limitValue": 5,
                                  "unlimited": false,
                                  "enabled": true
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code", is("E409-CON")));

        mockMvc.perform(delete("/admin/billing/plans/{planId}/entitlements/{entitlementId}", planId, staffEntitlementId)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code", is("E409-CON")));
    }

    @Test
    void rejectsInvalidAndContradictoryEntitlementInputsWithUniformApiErrorResponse() throws Exception {
        long planId = createDraftPlan("validation", "Validation Plan", 1, true);

        // Missing entitlementKey -> Bean Validation (E400-GEN)
        mockMvc.perform(post("/admin/billing/plans/{planId}/entitlements", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "limitValue": 5
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        // Negative limitValue -> Bean Validation (E400-GEN)
        mockMvc.perform(post("/admin/billing/plans/{planId}/entitlements", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entitlementKey": "MAX_STAFF",
                                  "limitValue": -1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        // Contradictory: unlimited=true with limitValue -> E400-GEN
        mockMvc.perform(post("/admin/billing/plans/{planId}/entitlements", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entitlementKey": "MAX_STAFF",
                                  "limitValue": 10,
                                  "unlimited": true,
                                  "enabled": true
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        // Contradictory: enabled=false with unlimited=true -> E400-GEN
        mockMvc.perform(post("/admin/billing/plans/{planId}/entitlements", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entitlementKey": "MONTHLY_REMINDER_SMS",
                                  "unlimited": true,
                                  "enabled": false
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        // Contradictory: enabled=false with limitValue != null -> E400-GEN
        mockMvc.perform(post("/admin/billing/plans/{planId}/entitlements", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entitlementKey": "MONTHLY_REMINDER_SMS",
                                  "limitValue": 25,
                                  "unlimited": false,
                                  "enabled": false
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        // Missing limitValue on enabled non-unlimited numeric key -> E400-GEN
        mockMvc.perform(post("/admin/billing/plans/{planId}/entitlements", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entitlementKey": "MONTHLY_APPOINTMENTS",
                                  "unlimited": false,
                                  "enabled": true
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        // Unknown entitlementKey enum -> E400-BAD
        mockMvc.perform(post("/admin/billing/plans/{planId}/entitlements", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entitlementKey": "NON_EXISTENT_KEY",
                                  "limitValue": 10
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-BAD")));

        // PUT validation errors on an existing entitlement
        MvcResult created = mockMvc.perform(post("/admin/billing/plans/{planId}/entitlements", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entitlementKey": "MAX_STAFF",
                                  "limitValue": 5
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long entitlementId = ((Number) JsonPath.read(created.getResponse().getContentAsString(), "$.id")).longValue();

        mockMvc.perform(put("/admin/billing/plans/{planId}/entitlements/{entitlementId}", planId, entitlementId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "limitValue": -2,
                                  "unlimited": false,
                                  "enabled": true
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        mockMvc.perform(put("/admin/billing/plans/{planId}/entitlements/{entitlementId}", planId, entitlementId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "limitValue": 10,
                                  "unlimited": true,
                                  "enabled": true
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        mockMvc.perform(put("/admin/billing/plans/{planId}/entitlements/{entitlementId}", planId, entitlementId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "limitValue": 10,
                                  "unlimited": false,
                                  "enabled": false
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        mockMvc.perform(put("/admin/billing/plans/{planId}/entitlements/{entitlementId}", planId, entitlementId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "limitValue": null,
                                  "unlimited": false,
                                  "enabled": true
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));
    }

    @Test
    void enforcesAdminAuthorizationOnEntitlementMutationEndpoints() throws Exception {
        long planId = createDraftPlan("authz", "Authz Plan", 1, true);
        MvcResult created = mockMvc.perform(post("/admin/billing/plans/{planId}/entitlements", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "entitlementKey": "MAX_STAFF",
                                  "limitValue": 5
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long entitlementId = ((Number) JsonPath.read(created.getResponse().getContentAsString(), "$.id")).longValue();

        String createPayload = """
                {
                  "entitlementKey": "MAX_SERVICE_OFFERINGS",
                  "limitValue": 10
                }
                """;
        String updatePayload = """
                {
                  "limitValue": 20,
                  "unlimited": false,
                  "enabled": true
                }
                """;

        // Unauthenticated -> 401
        mockMvc.perform(post("/admin/billing/plans/{planId}/entitlements", planId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(put("/admin/billing/plans/{planId}/entitlements/{entitlementId}", planId, entitlementId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/admin/billing/plans/{planId}/entitlements/{entitlementId}", planId, entitlementId))
                .andExpect(status().isUnauthorized());

        // BUSINESS_OWNER -> 403
        mockMvc.perform(post("/admin/billing/plans/{planId}/entitlements", planId)
                        .with(user("owner").roles("BUSINESS_OWNER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/admin/billing/plans/{planId}/entitlements/{entitlementId}", planId, entitlementId)
                        .with(user("owner").roles("BUSINESS_OWNER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/admin/billing/plans/{planId}/entitlements/{entitlementId}", planId, entitlementId)
                        .with(user("owner").roles("BUSINESS_OWNER")))
                .andExpect(status().isForbidden());

        // USER -> 403
        mockMvc.perform(post("/admin/billing/plans/{planId}/entitlements", planId)
                        .with(user("customer").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/admin/billing/plans/{planId}/entitlements/{entitlementId}", planId, entitlementId)
                        .with(user("customer").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/admin/billing/plans/{planId}/entitlements/{entitlementId}", planId, entitlementId)
                        .with(user("customer").roles("USER")))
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

    private void addFreeMonthlyPrice(long planId) throws Exception {
        mockMvc.perform(post("/admin/billing/plans/{planId}/prices", planId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "billingInterval": "MONTHLY",
                                  "currency": "TRY",
                                  "amount": 0.00
                                }
                                """))
                .andExpect(status().isCreated());
    }
}
