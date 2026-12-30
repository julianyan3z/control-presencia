package software.ulpgc.presence.infrastructure.adapters.in.http;

import software.ulpgc.presence.architecture.domain.attendance.DailyAttendance;
import software.ulpgc.presence.architecture.domain.attendance.Incident;
import software.ulpgc.presence.architecture.domain.attendance.WorkSession;
import software.ulpgc.presence.architecture.domain.schedule.PlannedInterval;

import java.util.List;

/** The attendance of a person in a period, with its totals and the detail of each day. */
record AttendanceJson(String personId, long expectedMinutes, long workedMinutes, long balanceMinutes,
                      List<DayJson> days) {

    record DayJson(String date, String status, long expectedMinutes, long workedMinutes, long balanceMinutes,
                   List<PlannedJson> planned, List<SessionJson> sessions, List<IncidentJson> incidents) {
        static DayJson from(DailyAttendance day) {
            return new DayJson(day.date().toString(), day.status().name(),
                    day.expected().toMinutes(), day.worked().toMinutes(), day.balance().toMinutes(),
                    day.planned().stream().map(PlannedJson::from).toList(),
                    day.sessions().stream().map(SessionJson::from).toList(),
                    day.incidents().stream().map(IncidentJson::from).toList());
        }
    }

    record PlannedJson(String start, String end, boolean attendanceRequired) {
        static PlannedJson from(PlannedInterval interval) {
            return new PlannedJson(interval.start().toString(), interval.end().toString(),
                    interval.attendanceRequired());
        }
    }

    /** Without an end, the person has not clocked out. */
    record SessionJson(String start, String end) {
        static SessionJson from(WorkSession session) {
            return new SessionJson(session.start().toString(), session.end().map(Object::toString).orElse(null));
        }
    }

    record IncidentJson(String type, String plannedStart, long minutes) {
        static IncidentJson from(Incident incident) {
            return new IncidentJson(incident.type().name(), incident.interval().start().toString(),
                    incident.time().toMinutes());
        }
    }

    static AttendanceJson from(String personId, List<DailyAttendance> attendance) {
        List<DayJson> days = attendance.stream().map(DayJson::from).toList();
        long expected = 0;
        long worked = 0;
        for (DayJson day : days) {
            expected += day.expectedMinutes();
            worked += day.workedMinutes();
        }
        return new AttendanceJson(personId, expected, worked, worked - expected, days);
    }
}
