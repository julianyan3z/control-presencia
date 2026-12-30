package software.ulpgc.presence.architecture.domain.calendar;

import software.ulpgc.presence.architecture.domain.schedule.PlannedInterval;
import software.ulpgc.presence.architecture.domain.schedule.Schedule;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Decides what work is expected from a person on a date.
 * Exceptions come first, then holidays, and finally the assigned schedule.
 * A personal assignment takes precedence over the one of the group.
 */
public record WorkCalendar(List<Assignment> assignments, Set<LocalDate> holidays, List<ScheduleException> exceptions) {
    public WorkCalendar {
        assignments = List.copyOf(assignments);
        holidays = Set.copyOf(holidays);
        exceptions = List.copyOf(exceptions);
    }

    public Optional<Schedule> scheduleFor(Person person, LocalDate date) {
        return assignments.stream()
                .filter(assignment -> assignment.appliesTo(person, date))
                .max(Comparator.comparing(Assignment::isPersonal))
                .map(Assignment::schedule);
    }

    public boolean hasAssignmentsFor(Person person) {
        return assignments.stream().anyMatch(assignment -> assignment.target().includes(person));
    }

    public List<PlannedInterval> plannedFor(Person person, LocalDate date) {
        return exceptionFor(person, date)
                .map(exception -> exception.slots().stream().map(slot -> slot.on(date)).toList())
                .orElseGet(() -> plannedBySchedule(person, date));
    }

    private Optional<ScheduleException> exceptionFor(Person person, LocalDate date) {
        return exceptions.stream()
                .filter(exception -> exception.appliesTo(person, date))
                .findFirst();
    }

    private List<PlannedInterval> plannedBySchedule(Person person, LocalDate date) {
        return scheduleFor(person, date)
                .filter(schedule -> schedule.info().worksOnHolidays() || !holidays.contains(date))
                .map(schedule -> schedule.plannedOn(date))
                .orElse(List.of());
    }
}
