package software.ulpgc.presence.architecture.ports.in;

import software.ulpgc.presence.architecture.domain.calendar.Assignment;
import software.ulpgc.presence.architecture.domain.calendar.AssignmentTarget;
import software.ulpgc.presence.architecture.domain.calendar.DatePeriod;
import software.ulpgc.presence.architecture.domain.calendar.Holiday;
import software.ulpgc.presence.architecture.domain.calendar.ScheduleException;
import software.ulpgc.presence.architecture.domain.schedule.Schedule;
import software.ulpgc.presence.architecture.domain.schedule.TimeSlot;

import java.util.List;

public interface ScheduleUseCases {
    void add(Schedule schedule);

    List<Schedule> findAll();

    Assignment assign(String scheduleId, AssignmentTarget target, DatePeriod period);

    List<Assignment> assignments();

    void addHoliday(Holiday holiday);

    List<Holiday> holidays();

    ScheduleException addException(String personId, DatePeriod period, String reason, List<TimeSlot> slots);

    List<ScheduleException> exceptions();
}
