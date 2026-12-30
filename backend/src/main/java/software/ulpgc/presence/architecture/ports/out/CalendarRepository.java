package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.domain.calendar.Assignment;
import software.ulpgc.presence.architecture.domain.calendar.ScheduleException;

import java.time.LocalDate;

/** Changes the data that makes up the work calendar. */
public interface CalendarRepository extends WorkCalendarProvider {
    void addAssignment(Assignment assignment);

    void addHoliday(LocalDate date, String name);

    void addException(ScheduleException exception);
}
