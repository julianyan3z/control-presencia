package software.ulpgc.presence.architecture.ports.in;

import software.ulpgc.presence.architecture.domain.attendance.ClockEvent;
import software.ulpgc.presence.architecture.domain.attendance.DailyAttendance;

import java.time.LocalDate;
import java.util.List;

/** Queries about one person between two dates, both included. */
public interface ReportUseCases {
    List<ClockEvent> clockEvents(String personId, LocalDate from, LocalDate to);

    List<DailyAttendance> attendance(String personId, LocalDate from, LocalDate to);
}
