package RandevuApp.domain.subscription;

import RandevuApp.domain.auth.model.SecurityUser;
import RandevuApp.domain.business.model.Address;
import RandevuApp.domain.business.model.Business;
import RandevuApp.domain.business.model.BusinessType;
import RandevuApp.domain.business.repository.BusinessRepository;
import RandevuApp.domain.user.model.Role;
import RandevuApp.domain.user.model.User;
import RandevuApp.domain.user.model.UserStatus;
import RandevuApp.domain.user.repository.UserRepository;
import RandevuApp.support.AbstractIntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BusinessBillingProfileIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BusinessRepository businessRepository;

    private User ownerA;
    private User ownerB;
    private User regularUser;
    private User adminUser;
    private Business businessA;
    private Business businessB;

    @BeforeEach
    void setUpFixtures() {
        ownerA = createUser("+905559230001", "bp-owner-a@example.com", "Ali", "Kaya", Set.of(Role.BUSINESS_OWNER));
        ownerB = createUser("+905559230002", "bp-owner-b@example.com", "Veli", "Demir", Set.of(Role.BUSINESS_OWNER));
        regularUser = createUser("+905559230003", "bp-customer@example.com", "Can", "Yılmaz", Set.of(Role.USER));
        adminUser = createUser("+905559230004", "bp-admin@example.com", "Admin", "User", Set.of(Role.ADMIN));

        businessA = createBusiness("Salon A", "bp-salon-a", ownerA);
        businessB = createBusiness("Salon B", "bp-salon-b", ownerB);
    }

    @AfterEach
    void tearDownFixtures() {
        List<Long> businessIds = List.of(businessA.getId(), businessB.getId());
        List<Long> userIds = List.of(ownerA.getId(), ownerB.getId(), regularUser.getId(), adminUser.getId());

        for (Long businessId : businessIds) {
            jdbcTemplate.update("DELETE FROM business_billing_profiles WHERE business_id = ?", businessId);
            jdbcTemplate.update("DELETE FROM business WHERE id = ?", businessId);
        }
        for (Long userId : userIds) {
            jdbcTemplate.update("DELETE FROM user_roles WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", userId);
        }
    }

    @Test
    void businessOwnerCanCreateReadUpdateAndRecreateAfterSoftDelete() throws Exception {
        Boolean partialIndexExists = jdbcTemplate.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM pg_indexes WHERE schemaname = 'public' AND indexname = 'idx_business_billing_profile_active_business')",
                Boolean.class
        );
        assertThat(partialIndexExists).isTrue();

        // GET before creation returns 404
        mockMvc.perform(get("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .with(user(new SecurityUser(ownerA))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code", is("E404-RES")));

        // PUT creates COMPANY billing profile with default TR countryCode and normalized fields
        MvcResult createResult = mockMvc.perform(put("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .with(user(new SecurityUser(ownerA)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "taxpayerType": "COMPANY",
                                  "legalTitle": "  Salon A Güzellik Ltd. Şti. ",
                                  "taxNumber": " 8760047464 ",
                                  "taxOffice": " Kadıköy Vergi Dairesi ",
                                  "billingAddress": " Bağdat Caddesi No:123 ",
                                  "city": " İstanbul ",
                                  "district": " Kadıköy ",
                                  "invoicingEmail": "Muhasebe@SalonA.COM.TR",
                                  "eInvoiceRegistered": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.businessId", is(businessA.getId().intValue())))
                .andExpect(jsonPath("$.taxpayerType", is("COMPANY")))
                .andExpect(jsonPath("$.legalTitle", is("Salon A Güzellik Ltd. Şti.")))
                .andExpect(jsonPath("$.taxNumber", is("8760047464")))
                .andExpect(jsonPath("$.taxOffice", is("Kadıköy Vergi Dairesi")))
                .andExpect(jsonPath("$.billingAddress", is("Bağdat Caddesi No:123")))
                .andExpect(jsonPath("$.city", is("İstanbul")))
                .andExpect(jsonPath("$.district", is("Kadıköy")))
                .andExpect(jsonPath("$.countryCode", is("TR")))
                .andExpect(jsonPath("$.invoicingEmail", is("muhasebe@salona.com.tr")))
                .andExpect(jsonPath("$.eInvoiceRegistered", is(true)))
                .andExpect(jsonPath("$.createdAt", notNullValue()))
                .andExpect(jsonPath("$.updatedAt", notNullValue()))
                .andReturn();

        Number createdId = JsonPath.read(createResult.getResponse().getContentAsString(), "$.id");

        // GET retrieves persisted profile
        mockMvc.perform(get("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .with(user(new SecurityUser(ownerA))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(createdId.intValue())))
                .andExpect(jsonPath("$.taxNumber", is("8760047464")))
                .andExpect(jsonPath("$.taxOffice", is("Kadıköy Vergi Dairesi")));

        // PUT updates existing profile in place (switches COMPANY -> INDIVIDUAL, clears optional taxOffice)
        mockMvc.perform(put("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .with(user(new SecurityUser(ownerA)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(billingProfileJson(
                                "INDIVIDUAL",
                                "Ali Kaya",
                                "10000000146",
                                null,
                                "tr",
                                "ali.kaya@example.com",
                                false
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(createdId.intValue())))
                .andExpect(jsonPath("$.businessId", is(businessA.getId().intValue())))
                .andExpect(jsonPath("$.taxpayerType", is("INDIVIDUAL")))
                .andExpect(jsonPath("$.legalTitle", is("Ali Kaya")))
                .andExpect(jsonPath("$.taxNumber", is("10000000146")))
                .andExpect(jsonPath("$.taxOffice", nullValue()))
                .andExpect(jsonPath("$.countryCode", is("TR")))
                .andExpect(jsonPath("$.invoicingEmail", is("ali.kaya@example.com")))
                .andExpect(jsonPath("$.eInvoiceRegistered", is(false)));

        Integer activeCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM business_billing_profiles WHERE business_id = ? AND is_deleted = false",
                Integer.class,
                businessA.getId()
        );
        assertThat(activeCount).isEqualTo(1);

        // Soft-deleting the profile allows creating a new active profile via partial unique index (ADR-0004)
        jdbcTemplate.update("UPDATE business_billing_profiles SET is_deleted = true WHERE id = ?", createdId.longValue());

        mockMvc.perform(get("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .with(user(new SecurityUser(ownerA))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code", is("E404-RES")));

        MvcResult recreated = mockMvc.perform(put("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .with(user(new SecurityUser(ownerA)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(billingProfileJson(
                                "COMPANY",
                                "Salon A Yeni Ltd.",
                                "8760047464",
                                "Beşiktaş",
                                "TR",
                                "yeni@salona.com",
                                true
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.legalTitle", is("Salon A Yeni Ltd.")))
                .andReturn();

        Number recreatedId = JsonPath.read(recreated.getResponse().getContentAsString(), "$.id");
        assertThat(recreatedId.longValue()).isNotEqualTo(createdId.longValue());
    }

    @Test
    void rejectsInvalidVknTcknChecksumsMissingTaxOfficeAndMalformedFieldsWithUniformApiErrorResponse() throws Exception {
        List<String> invalidPayloads = List.of(
                // COMPANY with 11-digit TCKN instead of 10-digit VKN
                billingProfileJson("COMPANY", "Salon A Ltd.", "10000000146", "Kadıköy", "TR", "billing@salona.com", false),
                // COMPANY with 10-digit VKN failing checksum
                billingProfileJson("COMPANY", "Salon A Ltd.", "8760047465", "Kadıköy", "TR", "billing@salona.com", false),
                // COMPANY with blank taxOffice
                billingProfileJson("COMPANY", "Salon A Ltd.", "8760047464", "   ", "TR", "billing@salona.com", false),
                // INDIVIDUAL with 10-digit VKN instead of 11-digit TCKN
                billingProfileJson("INDIVIDUAL", "Ali Kaya", "8760047464", null, "TR", "ali@salona.com", false),
                // INDIVIDUAL with 11-digit TCKN failing checksum
                billingProfileJson("INDIVIDUAL", "Ali Kaya", "10000000145", null, "TR", "ali@salona.com", false),
                // INDIVIDUAL with leading-zero 11-digit number
                billingProfileJson("INDIVIDUAL", "Ali Kaya", "01000000146", null, "TR", "ali@salona.com", false),
                // Invalid invoicing email
                billingProfileJson("INDIVIDUAL", "Ali Kaya", "10000000146", null, "TR", "invalid-email", false),
                // Invalid invoicing email (missing TLD)
                billingProfileJson("INDIVIDUAL", "Ali Kaya", "10000000146", null, "TR", "ali@localhost", false),
                // Invalid country code
                billingProfileJson("INDIVIDUAL", "Ali Kaya", "10000000146", null, "TUR", "ali@salona.com", false)
        );

        for (String payload : invalidPayloads) {
            mockMvc.perform(put("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                            .with(user(new SecurityUser(ownerA)))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code", is("E400-GEN")))
                    .andExpect(jsonPath("$.message", notNullValue()));
        }
    }

    @Test
    void enforcesStrictMultiTenantOwnershipAndRoleAuthorization() throws Exception {
        String validPayload = billingProfileJson(
                "COMPANY",
                "Salon A Ltd.",
                "8760047464",
                "Kadıköy",
                "TR",
                "billing@salona.com",
                false
        );

        // Seed Business A profile as Owner A
        mockMvc.perform(put("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .with(user(new SecurityUser(ownerA)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload))
                .andExpect(status().isOk());

        // Unauthenticated requests -> 401
        mockMvc.perform(get("/businesses/{businessId}/subscription/billing-profile", businessA.getId()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload))
                .andExpect(status().isUnauthorized());

        // Non-owner role USER -> 403
        mockMvc.perform(get("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .with(user(new SecurityUser(regularUser))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code", is("E403-AUTH")));
        mockMvc.perform(put("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .with(user(new SecurityUser(regularUser)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code", is("E403-AUTH")));

        // Non-owner role ADMIN -> 403
        mockMvc.perform(get("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .with(user(new SecurityUser(adminUser))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code", is("E403-AUTH")));
        mockMvc.perform(put("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .with(user(new SecurityUser(adminUser)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code", is("E403-AUTH")));

        // Different BUSINESS_OWNER (Owner B) attempting to read/write Business A -> 403
        mockMvc.perform(get("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .with(user(new SecurityUser(ownerB))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code", is("E403-AUTH")));
        mockMvc.perform(put("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .with(user(new SecurityUser(ownerB)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(billingProfileJson(
                                "INDIVIDUAL",
                                "Hijack Attempt",
                                "10000000146",
                                null,
                                "TR",
                                "evil@example.com",
                                false
                        )))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code", is("E403-AUTH")));

        // Owner B accessing non-existent businessId -> 403
        mockMvc.perform(get("/businesses/{businessId}/subscription/billing-profile", 999999L)
                        .with(user(new SecurityUser(ownerB))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code", is("E403-AUTH")));

        // Owner A's profile remains completely intact
        mockMvc.perform(get("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .with(user(new SecurityUser(ownerA))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.legalTitle", is("Salon A Ltd.")))
                .andExpect(jsonPath("$.taxNumber", is("8760047464")));

        // Owner B can still independently create a profile for Business B
        mockMvc.perform(put("/businesses/{businessId}/subscription/billing-profile", businessB.getId())
                        .with(user(new SecurityUser(ownerB)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(billingProfileJson(
                                "INDIVIDUAL",
                                "Veli Demir",
                                "19090909018",
                                null,
                                "TR",
                                "veli@salonb.com",
                                false
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.businessId", is(businessB.getId().intValue())))
                .andExpect(jsonPath("$.taxNumber", is("19090909018")));
    }

    private String billingProfileJson(
            String taxpayerType,
            String legalTitle,
            String taxNumber,
            String taxOffice,
            String countryCode,
            String invoicingEmail,
            boolean eInvoiceRegistered
    ) {
        String taxOfficeField = taxOffice == null ? "" : "\"taxOffice\": \"" + taxOffice + "\",\n";
        String countryCodeField = countryCode == null ? "" : "\"countryCode\": \"" + countryCode + "\",\n";
        return """
                {
                  "taxpayerType": "%s",
                  "legalTitle": "%s",
                  "taxNumber": "%s",
                  %s"billingAddress": "Address 1",
                  "city": "İstanbul",
                  "district": "Kadıköy",
                  %s"invoicingEmail": "%s",
                  "eInvoiceRegistered": %s
                }
                """.formatted(
                taxpayerType,
                legalTitle,
                taxNumber,
                taxOfficeField,
                countryCodeField,
                invoicingEmail,
                eInvoiceRegistered
        );
    }

    private User createUser(String phone, String email, String firstName, String lastName, Set<Role> roles) {
        User user = User.builder()
                .phoneNumber(phone)
                .email(email)
                .password("encoded-password-123")
                .firstName(firstName)
                .lastName(lastName)
                .roles(roles)
                .status(UserStatus.ACTIVE)
                .build();
        return userRepository.save(user);
    }

    private Business createBusiness(String name, String slug, User owner) {
        Business business = Business.builder()
                .name(name)
                .slug(slug)
                .timeZone("Europe/Istanbul")
                .businessType(BusinessType.HAIR_SALON)
                .address(Address.builder()
                        .city("İstanbul")
                        .district("Kadıköy")
                        .fullAddress("Bağdat Cad. No:1")
                        .build())
                .active(true)
                .owner(owner)
                .build();
        return businessRepository.save(business);
    }
}
