package RandevuApp.support;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class MutableClockTest {

    @Test
    void defaultsToUtcSystemTimeUntilPinned() {
        MutableClock clock = new MutableClock();

        assertThat(clock.getZone()).isEqualTo(ZoneOffset.UTC);
        Instant before = Instant.now();
        Instant observed = clock.instant();
        Instant after = Instant.now();
        assertThat(observed).isBetween(before.minusSeconds(1), after.plusSeconds(1));
    }

    @Test
    void pinsAdvancesAndResetsDeterministically() {
        MutableClock clock = new MutableClock();
        Instant start = Instant.parse("2026-03-01T08:00:00Z");

        clock.setInstant(start);
        assertThat(clock.instant()).isEqualTo(start);

        clock.advance(Duration.ofDays(7).plusHours(2));
        assertThat(clock.instant()).isEqualTo(Instant.parse("2026-03-08T10:00:00Z"));

        clock.reset();
        Instant before = Instant.now();
        Instant afterReset = clock.instant();
        Instant after = Instant.now();
        assertThat(afterReset).isBetween(before.minusSeconds(1), after.plusSeconds(1));
    }

    @Test
    void zonedViewTracksUpdatesToUnderlyingMutableClock() {
        MutableClock clock = new MutableClock();
        ZoneId istanbul = ZoneId.of("Europe/Istanbul");
        Clock zonedView = clock.withZone(istanbul);

        Instant initial = Instant.parse("2026-03-01T09:00:00Z");
        clock.setInstant(initial);
        assertThat(zonedView.getZone()).isEqualTo(istanbul);
        assertThat(zonedView.instant()).isEqualTo(initial);

        clock.advance(Duration.ofHours(3));
        assertThat(zonedView.instant()).isEqualTo(Instant.parse("2026-03-01T12:00:00Z"));
    }
}
