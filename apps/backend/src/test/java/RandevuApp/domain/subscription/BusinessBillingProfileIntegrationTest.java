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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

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
        jdbcTemplate.execute("DELETE FROM business_billing_profiles");
        jdbcTemplate.execute("DELETE FROM business");
        jdbcTemplate.execute("DELETE FROM business_settings");
        jdbcTemplate.execute("DELETE FROM user_roles");
        jdbcTemplate.execute("DELETE FROM users");

        ownerA = createUser("+905551110001", "ownerA@example.com", "Ali", "Kaya", Set.of(Role.BUSINESS_OWNER));
        ownerB = createUser("+905551110002", "ownerB@example.com", "Veli", "Demir", Set.of(Role.BUSINESS_OWNER));
        regularUser = createUser("+905551110003", "customer@example.com", "Can", "Yılmaz", Set.of(Role.USER));
        adminUser = createUser("+905551110004", "admin@example.com", "Admin", "User", Set.of(Role.ADMIN));

        businessA = createBusiness("Salon A", "salon-a", ownerA);
        businessB = createBusiness("Salon B", "salon-b", ownerB);
    }

    @Test
    void businessOwnerCanCreateReadAndUpdateBillingProfileInPlace() throws Exception {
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
                        .content("""
                                {
                                  "taxpayerType": "INDIVIDUAL",
                                  "legalTitle": "Ali Kaya",
                                  "taxNumber": "10000000146",
                                  "billingAddress": "Atatürk Bulvarı No:5",
                                  "city": "Ankara",
                                  "district": "Çankaya",
                                  "countryCode": "tr",
                                  "invoicingEmail": "ali.kaya@example.com",
                                  "eInvoiceRegistered": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(createdId.intValue())))
                .andExpect(jsonPath("$.businessId", is(businessA.getId().intValue())))
                .andExpect(jsonPath("$.taxpayerType", is("INDIVIDUAL")))
                .andExpect(jsonPath("$.legalTitle", is("Ali Kaya")))
                .andExpect(jsonPath("$.taxNumber", is("10000000146")))
                .andExpect(jsonPath("$.taxOffice", nullValue()))
                .andExpect(jsonPath("$.city", is("Ankara")))
                .andExpect(jsonPath("$.district", is("Çankaya")))
                .andExpect(jsonPath("$.countryCode", is("TR")))
                .andExpect(jsonPath("$.invoicingEmail", is("ali.kaya@example.com")))
                .andExpect(jsonPath("$.eInvoiceRegistered", is(false)));

        Integer rowCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM business_billing_profiles WHERE business_id = ?",
                Integer.class,
                businessA.getId()
        );
        assertThat(rowCount).isEqualTo(1);
    }

    @Test
    void rejectsInvalidVknTcknChecksumsMissingTaxOfficeAndMalformedFieldsWithUniformApiErrorResponse() throws Exception {
        // COMPANY with 11-digit TCKN instead of 10-digit VKN
        mockMvc.perform(put("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .with(user(new SecurityUser(ownerA)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "taxpayerType": "COMPANY",
                                  "legalTitle": "Salon A Ltd.",
                                  "taxNumber": "10000000146",
                                  "taxOffice": "Kadıköy",
                                  "billingAddress": "Address 1",
                                  "city": "İstanbul",
                                  "district": "Kadıköy",
                                  "invoicingEmail": "billing@salona.com"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")))
                .andExpect(jsonPath("$.message", notNullValue()));

        // COMPANY with 10-digit VKN failing checksum
        mockMvc.perform(put("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .with(user(new SecurityUser(ownerA)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "taxpayerType": "COMPANY",
                                  "legalTitle": "Salon A Ltd.",
                                  "taxNumber": "8760047465",
                                  "taxOffice": "Kadıköy",
                                  "billingAddress": "Address 1",
                                  "city": "İstanbul",
                                  "district": "Kadıköy",
                                  "invoicingEmail": "billing@salona.com"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        // COMPANY without taxOffice
        mockMvc.perform(put("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .with(user(new SecurityUser(ownerA)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "taxpayerType": "COMPANY",
                                  "legalTitle": "Salon A Ltd.",
                                  "taxNumber": "8760047464",
                                  "taxOffice": "   ",
                                  "billingAddress": "Address 1",
                                  "city": "İstanbul",
                                  "district": "Kadıköy",
                                  "invoicingEmail": "billing@salona.com"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        // INDIVIDUAL with 10-digit VKN instead of 11-digit TCKN
        mockMvc.perform(put("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .with(user(new SecurityUser(ownerA)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "taxpayerType": "INDIVIDUAL",
                                  "legalTitle": "Ali Kaya",
                                  "taxNumber": "8760047464",
                                  "billingAddress": "Address 1",
                                  "city": "İstanbul",
                                  "district": "Kadıköy",
                                  "invoicingEmail": "ali@salona.com"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        // INDIVIDUAL with 11-digit TCKN failing checksum
        mockMvc.perform(put("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .with(user(new SecurityUser(ownerA)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "taxpayerType": "INDIVIDUAL",
                                  "legalTitle": "Ali Kaya",
                                  "taxNumber": "10000000145",
                                  "billingAddress": "Address 1",
                                  "city": "İstanbul",
                                  "district": "Kadıköy",
                                  "invoicingEmail": "ali@salona.com"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        // Invalid invoicing email
        mockMvc.perform(put("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .with(user(new SecurityUser(ownerA)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "taxpayerType": "INDIVIDUAL",
                                  "legalTitle": "Ali Kaya",
                                  "taxNumber": "10000000146",
                                  "billingAddress": "Address 1",
                                  "city": "İstanbul",
                                  "district": "Kadıköy",
                                  "invoicingEmail": "invalid-email"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        // Invalid invoicing email (missing TLD)
        mockMvc.perform(put("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .with(user(new SecurityUser(ownerA)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "taxpayerType": "INDIVIDUAL",
                                  "legalTitle": "Ali Kaya",
                                  "taxNumber": "10000000146",
                                  "billingAddress": "Address 1",
                                  "city": "İstanbul",
                                  "district": "Kadıköy",
                                  "invoicingEmail": "ali@localhost"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));

        // Invalid country code
        mockMvc.perform(put("/businesses/{businessId}/subscription/billing-profile", businessA.getId())
                        .with(user(new SecurityUser(ownerA)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "taxpayerType": "INDIVIDUAL",
                                  "legalTitle": "Ali Kaya",
                                  "taxNumber": "10000000146",
                                  "billingAddress": "Address 1",
                                  "city": "İstanbul",
                                  "district": "Kadıköy",
                                  "countryCode": "TUR",
                                  "invoicingEmail": "ali@salona.com"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("E400-GEN")));
    }

    @Test
    void enforcesStrictMultiTenantOwnershipAndRoleAuthorization() throws Exception {
        String validPayload = """
                {
                  "taxpayerType": "COMPANY",
                  "legalTitle": "Salon A Ltd.",
                  "taxNumber": "8760047464",
                  "taxOffice": "Kadıköy",
                  "billingAddress": "Address 1",
                  "city": "İstanbul",
                  "district": "Kadıköy",
                  "invoicingEmail": "billing@salona.com",
                  "eInvoiceRegistered": false
                }
                """;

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
                        .content("""
                                {
                                  "taxpayerType": "INDIVIDUAL",
                                  "legalTitle": "Hijack Attempt",
                                  "taxNumber": "10000000146",
                                  "billingAddress": "Evil Street",
                                  "city": "İstanbul",
                                  "district": "Beşiktaş",
                                  "invoicingEmail": "evil@example.com"
                                }
                                """))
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
                        .content("""
                                {
                                  "taxpayerType": "INDIVIDUAL",
                                  "legalTitle": "Veli Demir",
                                  "taxNumber": "19090909018",
                                  "billingAddress": "İstiklal Cad. No:1",
                                  "city": "İstanbul",
                                  "district": "Beyoğlu",
                                  "invoicingEmail": "veli@salonb.com"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.businessId", is(businessB.getId().intValue())))
                .andExpect(jsonPath("$.taxNumber", is("19090909018")));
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
