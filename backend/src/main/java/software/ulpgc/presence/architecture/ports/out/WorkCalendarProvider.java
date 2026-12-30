package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.domain.calendar.WorkCalendar;

public interface WorkCalendarProvider {
    WorkCalendar current();
}
