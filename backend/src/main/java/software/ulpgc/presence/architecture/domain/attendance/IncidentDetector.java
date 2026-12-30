package software.ulpgc.presence.architecture.domain.attendance;

import software.ulpgc.presence.architecture.domain.attendance.Incident.Type;
import software.ulpgc.presence.architecture.domain.schedule.PlannedInterval;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Compares work sessions with the planned intervals. Remote on-call duties never produce incidents. */
public final class IncidentDetector {
    private static final Duration EARLY_ARRIVAL_MARGIN = Duration.ofHours(2);
    private static final Duration CLOCK_OUT_MARGIN = Duration.ofHours(2);

    private final Duration tolerance;

    public IncidentDetector(int toleranceMinutes) {
        this.tolerance = Duration.ofMinutes(toleranceMinutes);
    }

    public List<Incident> detect(List<PlannedInterval> planned, List<WorkSession> sessions, LocalDateTime now) {
        List<Incident> incidents = new ArrayList<>();
        for (PlannedInterval interval : planned) {
            boolean shouldHaveStarted = now.isAfter(interval.start().plus(tolerance));
            if (interval.attendanceRequired() && shouldHaveStarted) {
                incidents.addAll(detectIn(interval, sessionsIn(interval, sessions), now));
            }
        }
        return incidents;
    }

    private List<Incident> detectIn(PlannedInterval interval, List<WorkSession> sessions, LocalDateTime now) {
        if (sessions.isEmpty()) return List.of(notArrived(interval, now));

        List<Incident> incidents = new ArrayList<>();
        WorkSession first = sessions.getFirst();
        WorkSession last = sessions.getLast();
        if (isLate(first, interval)) incidents.add(lateArrival(interval, first.start()));
        if (hasForgottenClockOut(last, interval, now)) incidents.add(missingClockOut(interval));
        if (hasLeftEarly(last, interval, now)) incidents.add(earlyDeparture(interval, last));
        return incidents;
    }

    private boolean isLate(WorkSession session, PlannedInterval interval) {
        return session.start().isAfter(interval.start().plus(tolerance));
    }

    private boolean hasForgottenClockOut(WorkSession session, PlannedInterval interval, LocalDateTime now) {
        return session.isOpen() && now.isAfter(interval.end().plus(CLOCK_OUT_MARGIN));
    }

    private boolean hasLeftEarly(WorkSession session, PlannedInterval interval, LocalDateTime now) {
        if (session.isOpen() || now.isBefore(interval.end())) return false;
        return session.end().orElseThrow().isBefore(interval.end().minus(tolerance));
    }

    private static Incident notArrived(PlannedInterval interval, LocalDateTime now) {
        return now.isBefore(interval.end())
                ? lateArrival(interval, now)
                : new Incident(Type.ABSENCE, interval, interval.duration());
    }

    private static Incident lateArrival(PlannedInterval interval, LocalDateTime arrival) {
        return new Incident(Type.LATE_ARRIVAL, interval, Duration.between(interval.start(), arrival));
    }

    private static Incident missingClockOut(PlannedInterval interval) {
        return new Incident(Type.MISSING_CLOCK_OUT, interval, Duration.ZERO);
    }

    private static Incident earlyDeparture(PlannedInterval interval, WorkSession session) {
        Duration missed = Duration.between(session.end().orElseThrow(), interval.end());
        return new Incident(Type.EARLY_DEPARTURE, interval, missed);
    }

    private static List<WorkSession> sessionsIn(PlannedInterval interval, List<WorkSession> sessions) {
        List<WorkSession> result = new ArrayList<>();
        for (WorkSession session : sessions) {
            if (belongsTo(interval, session)) result.add(session);
        }
        return result;
    }

    private static boolean belongsTo(PlannedInterval interval, WorkSession session) {
        if (!session.start().isBefore(interval.end())) return false;
        if (session.isOpen()) return startsCloseTo(interval, session);
        return session.end().orElseThrow().isAfter(interval.start());
    }

    /** An open session has no known end, so it only counts when it started close to the interval. */
    private static boolean startsCloseTo(PlannedInterval interval, WorkSession session) {
        return !session.start().isBefore(interval.start().minus(EARLY_ARRIVAL_MARGIN));
    }
}
