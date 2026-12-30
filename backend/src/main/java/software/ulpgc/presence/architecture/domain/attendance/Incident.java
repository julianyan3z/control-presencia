package software.ulpgc.presence.architecture.domain.attendance;

import software.ulpgc.presence.architecture.domain.schedule.PlannedInterval;

import java.time.Duration;

/** A deviation from the planned work. The time is the delay, the early exit or the missed work. */
public record Incident(Type type, PlannedInterval interval, Duration time) {
    public enum Type { LATE_ARRIVAL, EARLY_DEPARTURE, ABSENCE, MISSING_CLOCK_OUT }
}
