package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.domain.calendar.Assignment;
import software.ulpgc.presence.architecture.domain.calendar.Holiday;
import software.ulpgc.presence.architecture.domain.calendar.ScheduleException;

import java.util.List;

/** Changes the data that makes up the work calendar. */
public interface CalendarRepository extends WorkCalendarProvider {
    void addAssignment(Assignment assignment);

    void addHoliday(Holiday holiday);

    List<Holiday> holidays();

    void addException(ScheduleException exception);
}
