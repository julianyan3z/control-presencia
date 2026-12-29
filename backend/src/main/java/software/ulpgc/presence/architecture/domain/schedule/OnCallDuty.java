package software.ulpgc.presence.architecture.domain.schedule;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/** A duty planned for a concrete moment. It may last up to 24 hours. */
public record OnCallDuty(LocalDateTime start, Duration duration, OnCallMode mode) {
    private static final Duration MAX_DURATION = Duration.ofHours(24);

    public OnCallDuty {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(duration, "duration");
        Objects.requireNonNull(mode, "mode");
        if (!duration.isPositive() || duration.compareTo(MAX_DURATION) > 0) {
            throw new IllegalArgumentException("An on-call duty must last between 0 and 24 hours");
        }
    }

    public LocalDate workday() {
        return start.toLocalDate();
    }

    public LocalDateTime end() {
        return start.plus(duration);
    }

    public PlannedInterval toPlannedInterval() {
        return switch (mode) {
            case ON_SITE -> PlannedInterval.required(workday(), start, end());
            case REMOTE -> PlannedInterval.onCall(workday(), start, end());
        };
    }
}
