package software.ulpgc.presence.architecture.domain.attendance;

import software.ulpgc.presence.architecture.domain.attendance.Incident.Type;
import software.ulpgc.presence.architecture.domain.calendar.Person;
import software.ulpgc.presence.architecture.domain.calendar.WorkCalendar;
import software.ulpgc.presence.architecture.domain.schedule.PlannedInterval;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Compares what a person had to work with what the person worked, day by day. */
public final class AttendanceCalculator {
    private static final Duration LONGEST_SESSION = Duration.ofHours(26);

    private final Person person;
    private final WorkCalendar calendar;
    private final List<WorkSession> sessions;
    private final LocalDateTime now;

    public AttendanceCalculator(Person person, WorkCalendar calendar, List<WorkSession> sessions, LocalDateTime now) {
        this.person = person;
        this.calendar = calendar;
        this.sessions = List.copyOf(sessions);
        this.now = now;
    }

    public DailyAttendance on(LocalDate date) {
        List<PlannedInterval> planned = calendar.plannedFor(person, date);
        List<WorkSession> worked = sessionsOf(date);
        List<Incident> incidents = new IncidentDetector(toleranceOn(date)).detect(planned, sessions, now);
        DayStatus status = statusOf(planned, worked, incidents);
        return new DailyAttendance(date, status, planned, worked, incidents, expectedIn(planned));
    }

    private int toleranceOn(LocalDate date) {
        return calendar.scheduleFor(person, date).map(schedule -> schedule.info().toleranceMinutes()).orElse(0);
    }

    private List<WorkSession> sessionsOf(LocalDate date) {
        List<WorkSession> result = new ArrayList<>();
        for (WorkSession session : sessions) {
            if (workdayOf(session).equals(date)) result.add(session);
        }
        return result;
    }

    /** Someone who arrives after midnight to a night shift is still working the shift of the previous day. */
    private LocalDate workdayOf(WorkSession session) {
        LocalDate date = session.start().toLocalDate();
        for (LocalDate candidate : List.of(date, date.minusDays(1), date.plusDays(1))) {
            if (isPlannedOn(candidate, session)) return candidate;
        }
        return date;
    }

    private boolean isPlannedOn(LocalDate date, WorkSession session) {
        for (PlannedInterval interval : calendar.plannedFor(person, date)) {
            if (session.belongsTo(interval)) return true;
        }
        return false;
    }

    private Duration expectedIn(List<PlannedInterval> planned) {
        Duration total = Duration.ZERO;
        for (PlannedInterval interval : planned) {
            boolean finished = !interval.end().isAfter(now);
            if (interval.attendanceRequired() && finished) total = total.plus(interval.duration());
        }
        return total;
    }

    private DayStatus statusOf(List<PlannedInterval> planned, List<WorkSession> worked, List<Incident> incidents) {
        if (worked.isEmpty()) return statusWithoutSessions(planned, incidents);
        WorkSession last = worked.getLast();
        if (last.isOpen()) return isForgotten(last, incidents) ? DayStatus.MISSING_CLOCK_OUT : DayStatus.PRESENT;
        return incidents.isEmpty() ? DayStatus.COMPLETED : DayStatus.WITH_INCIDENTS;
    }

    private static DayStatus statusWithoutSessions(List<PlannedInterval> planned, List<Incident> incidents) {
        if (contains(incidents, Type.LATE_ARRIVAL)) return DayStatus.LATE;
        if (contains(incidents, Type.ABSENCE)) return DayStatus.ABSENT;
        for (PlannedInterval interval : planned) {
            if (interval.attendanceRequired()) return DayStatus.PENDING;
        }
        return DayStatus.DAY_OFF;
    }

    private boolean isForgotten(WorkSession session, List<Incident> incidents) {
        boolean tooLong = Duration.between(session.start(), now).compareTo(LONGEST_SESSION) > 0;
        return tooLong || contains(incidents, Type.MISSING_CLOCK_OUT);
    }

    private static boolean contains(List<Incident> incidents, Type type) {
        for (Incident incident : incidents) {
            if (incident.type() == type) return true;
        }
        return false;
    }
}
