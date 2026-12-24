package RandevuApp.support;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

public class MutableClock extends Clock {

    private final AtomicReference<Instant> pinnedInstant;
    private final ZoneId zone;

    public MutableClock() {
        this(new AtomicReference<>(), ZoneOffset.UTC);
    }

    private MutableClock(AtomicReference<Instant> pinnedInstant, ZoneId zone) {
        this.pinnedInstant = Objects.requireNonNull(pinnedInstant, "pinnedInstant must not be null");
        this.zone = Objects.requireNonNull(zone, "zone must not be null");
    }

    @Override
    public ZoneId getZone() {
        return zone;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        Objects.requireNonNull(zone, "zone must not be null");
        if (this.zone.equals(zone)) {
            return this;
        }
        return new MutableClock(this.pinnedInstant, zone);
    }

    @Override
    public Instant instant() {
        Instant pinned = pinnedInstant.get();
        return pinned != null ? pinned : Instant.now();
    }

    public void setInstant(Instant instant) {
        pinnedInstant.set(Objects.requireNonNull(instant, "instant must not be null"));
    }

    public void advance(Duration duration) {
        Objects.requireNonNull(duration, "duration must not be null");
        pinnedInstant.updateAndGet(current -> (current != null ? current : Instant.now()).plus(duration));
    }

    public void reset() {
        pinnedInstant.set(null);
    }
}
