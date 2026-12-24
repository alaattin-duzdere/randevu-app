package RandevuApp.support;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(IntegrationTestConfig.class)
public abstract class AbstractIntegrationTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected MutableClock testClock;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @Autowired
    protected RecordingMailSender recordingMailSender;

    @Autowired
    protected StubGeocodingPort stubGeocodingPort;

    @Autowired
    protected InMemoryTokenBlacklistService tokenBlacklistService;

    @Autowired
    protected FakeSubscriptionBillingPort fakeBillingPort;

    @BeforeEach
    void resetIntegrationTestState() {
        testClock.reset();
        recordingMailSender.clear();
        stubGeocodingPort.reset();
        tokenBlacklistService.clear();
        fakeBillingPort.reset();
    }
}
