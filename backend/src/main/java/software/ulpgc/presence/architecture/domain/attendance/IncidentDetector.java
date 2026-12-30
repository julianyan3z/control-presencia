package software.ulpgc.presence.architecture.domain.attendance;

import software.ulpgc.presence.architecture.domain.attendance.Incident.Type;
import software.ulpgc.presence.architecture.domain.schedule.PlannedInterval;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Compares work sessions with the planned intervals. Remote on-call duties never produce incidents. */
public final class IncidentDetector {
    private static final Duration EARLY_ARRIVAL_MARGIN = Duration.ofHours(2);
    private static final Duration CLOCK_OUT_MARGIN = Duration.ofHours(2);

    private final Duration tolerance;

    public IncidentDetector(int toleranceMinutes) {
        this.tolerance = Duration.ofMinutes(toleranceMinutes);
    }

    public List<Incident> detect(List<PlannedInterval> planned, List<WorkSession> sessions, LocalDateTime now) {
        return planned.stream()
                .filter(PlannedInterval::attendanceRequired)
                .filter(interval -> now.isAfter(interval.start().plus(tolerance)))
                .flatMap(interval -> detectIn(interval, sessionsIn(interval, sessions), now).stream())
                .toList();
    }

    private List<Incident> detectIn(PlannedInterval interval, List<WorkSession> sessions, LocalDateTime now) {
        boolean finished = !now.isBefore(interval.end());
        if (sessions.isEmpty()) {
            return List.of(finished
                    ? new Incident(Type.ABSENCE, interval, interval.duration())
                    : new Incident(Type.LATE_ARRIVAL, interval, Duration.between(interval.start(), now)));
        }
        List<Incident> incidents = new ArrayList<>();
        lateArrival(interval, sessions.getFirst()).ifPresent(incidents::add);
        if (finished) departure(interval, sessions.getLast(), now).ifPresent(incidents::add);
        return incidents;
    }

    private Optional<Incident> lateArrival(PlannedInterval interval, WorkSession first) {
        return first.start().isAfter(interval.start().plus(tolerance))
                ? Optional.of(new Incident(Type.LATE_ARRIVAL, interval, Duration.between(interval.start(), first.start())))
                : Optional.empty();
    }

    private Optional<Incident> departure(PlannedInterval interval, WorkSession last, LocalDateTime now) {
        if (last.isOpen()) {
            return now.isAfter(interval.end().plus(CLOCK_OUT_MARGIN))
                    ? Optional.of(new Incident(Type.MISSING_CLOCK_OUT, interval, Duration.ZERO))
                    : Optional.empty();
        }
        LocalDateTime end = last.end().orElseThrow();
        return end.isBefore(interval.end().minus(tolerance))
                ? Optional.of(new Incident(Type.EARLY_DEPARTURE, interval, Duration.between(end, interval.end())))
                : Optional.empty();
    }

    private static List<WorkSession> sessionsIn(PlannedInterval interval, List<WorkSession> sessions) {
        return sessions.stream().filter(session -> belongsTo(interval, session)).toList();
    }

    /** An open session has no known end, so it only counts when it started close to the interval. */
    private static boolean belongsTo(PlannedInterval interval, WorkSession session) {
        if (!session.start().isBefore(interval.end())) return false;
        return session.end()
                .map(end -> end.isAfter(interval.start()))
                .orElseGet(() -> !session.start().isBefore(interval.start().minus(EARLY_ARRIVAL_MARGIN)));
    }
}
