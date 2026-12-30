package software.ulpgc.presence.architecture.domain.attendance;

import software.ulpgc.presence.architecture.domain.schedule.PlannedInterval;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

/** The time between clocking in and out. It stays open until the person clocks out. */
public record WorkSession(LocalDateTime start, Optional<LocalDateTime> end) {
    private static final Duration EARLY_ARRIVAL_MARGIN = Duration.ofHours(2);

    public boolean isOpen() {
        return end.isEmpty();
    }

    public Duration worked() {
        return end.map(finish -> Duration.between(start, finish)).orElse(Duration.ZERO);
    }

    public boolean belongsTo(PlannedInterval interval) {
        if (!start.isBefore(interval.end())) return false;
        if (isOpen()) return startsCloseTo(interval);
        return end.get().isAfter(interval.start());
    }

    /** An open session has no known end, so it only counts when it started close to the interval. */
    private boolean startsCloseTo(PlannedInterval interval) {
        return !start.isBefore(interval.start().minus(EARLY_ARRIVAL_MARGIN));
    }
}
