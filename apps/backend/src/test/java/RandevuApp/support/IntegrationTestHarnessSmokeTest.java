package RandevuApp.support;

import RandevuApp.domain.auth.service.TokenBlacklistService;
import RandevuApp.integration.location.port.IGeocodingPort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class IntegrationTestHarnessSmokeTest extends AbstractIntegrationTest {

    private final Clock clock;
    private final JavaMailSender mailSender;
    private final IGeocodingPort geocodingPort;
    private final TokenBlacklistService blacklistService;

    @Autowired
    IntegrationTestHarnessSmokeTest(
            Clock clock,
            JavaMailSender mailSender,
            IGeocodingPort geocodingPort,
            TokenBlacklistService blacklistService
    ) {
        this.clock = clock;
        this.mailSender = mailSender;
        this.geocodingPort = geocodingPort;
        this.blacklistService = blacklistService;
    }

    @Test
    void connectsToEphemeralPostgresCreatesSchemaAndAppliesPartialIndexes() {
        Integer probe = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        String databaseName = jdbcTemplate.queryForObject("SELECT current_database()", String.class);
        String version = jdbcTemplate.queryForObject("SELECT version()", String.class);
        Boolean usersTableExists = jdbcTemplate.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = 'public' AND table_name = 'users')",
                Boolean.class
        );
        Boolean verifiedEmailPartialIndexExists = jdbcTemplate.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM pg_indexes WHERE schemaname = 'public' AND indexname = 'idx_users_verified_email')",
                Boolean.class
        );

        assertThat(probe).isEqualTo(1);
        assertThat(databaseName).isEqualTo("randevu_test");
        assertThat(version).containsIgnoringCase("PostgreSQL 17");
        assertThat(usersTableExists).isTrue();
        assertThat(verifiedEmailPartialIndexExists).isTrue();
    }

    @Test
    void supportsMockMvcWithSpringSecurity() throws Exception {
        mockMvc.perform(get("/common/timezones"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/common/timezones")
                        .with(user("smoke-test-user").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasItems("Europe/Istanbul", "UTC")));
    }

    @Test
    void injectsControllableUtcClockIntoApplicationContext() {
        Instant fixedStart = Instant.parse("2026-05-01T10:00:00Z");
        testClock.setInstant(fixedStart);

        assertThat(clock.getZone()).isEqualTo(ZoneOffset.UTC);
        assertThat(clock.instant()).isEqualTo(fixedStart);

        testClock.advance(Duration.ofDays(14));

        assertThat(clock.instant()).isEqualTo(Instant.parse("2026-05-15T10:00:00Z"));
    }

    @Test
    void isolatesExternalNetworkDependencies() {
        assertThat(mailSender).isSameAs(recordingMailSender);
        assertThat(geocodingPort).isSameAs(stubGeocodingPort);
        assertThat(blacklistService).isSameAs(tokenBlacklistService);
    }
}
