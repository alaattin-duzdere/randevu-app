package RandevuApp.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class TimeConfigTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(TimeConfig.class);

    @Test
    void registersUtcSystemClockByDefault() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(Clock.class);
            Clock clock = context.getBean(Clock.class);
            assertThat(clock.getZone()).isEqualTo(ZoneOffset.UTC);

            Instant before = Instant.now();
            Instant fromBean = clock.instant();
            Instant after = Instant.now();
            assertThat(fromBean).isBetween(before.minusSeconds(1), after.plusSeconds(1));
        });
    }

    @Test
    void allowsOverridingClockWithDeterministicTestBean() {
        Instant fixedInstant = Instant.parse("2026-06-15T12:00:00Z");

        contextRunner
                .withUserConfiguration(FixedClockOverrideConfig.class)
                .run(context -> {
                    Clock clock = context.getBean(Clock.class);
                    assertThat(clock.getZone()).isEqualTo(ZoneOffset.UTC);
                    assertThat(clock.instant()).isEqualTo(fixedInstant);
                });
    }

    @Configuration
    static class FixedClockOverrideConfig {
        @Bean
        @Primary
        Clock testClock() {
            return Clock.fixed(Instant.parse("2026-06-15T12:00:00Z"), ZoneOffset.UTC);
        }
    }
}
