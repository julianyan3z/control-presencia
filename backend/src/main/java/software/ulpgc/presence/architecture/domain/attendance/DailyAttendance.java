package software.ulpgc.presence.architecture.domain.attendance;

import software.ulpgc.presence.architecture.domain.schedule.PlannedInterval;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

/** What happened on a workday. The expected time only counts the intervals that have already finished. */
public record DailyAttendance(LocalDate date, DayStatus status, List<PlannedInterval> planned,
                              List<WorkSession> sessions, List<Incident> incidents, Duration expected) {
    public Duration worked() {
        Duration total = Duration.ZERO;
        for (WorkSession session : sessions) total = total.plus(session.worked());
        return total;
    }

    /** Positive when the person has worked more than expected and negative when less. */
    public Duration balance() {
        return worked().minus(expected);
    }
}
