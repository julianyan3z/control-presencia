package software.ulpgc.presence.architecture.domain.schedule;

import java.time.LocalDate;
import java.util.List;

/** Each kind of schedule knows which work it expects on a given date. */
public sealed interface Schedule
        permits ContinuousSchedule, SplitSchedule, RotatingShiftSchedule, OnCallSchedule {

    ScheduleInfo info();

    List<PlannedInterval> plannedOn(LocalDate date);
}
