package software.ulpgc.presence.architecture.domain.calendar;

import software.ulpgc.presence.architecture.domain.schedule.Schedule;

import java.time.LocalDate;
import java.util.Objects;

/** Applies a schedule to a person or group during a period. */
public record Assignment(String id, Schedule schedule, AssignmentTarget target, DatePeriod period) {
    public Assignment {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Assignment id is required");
        Objects.requireNonNull(schedule, "schedule");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(period, "period");
    }

    public boolean appliesTo(Person person, LocalDate date) {
        return target.includes(person) && period.contains(date);
    }

    public boolean isPersonal() {
        return target instanceof AssignmentTarget.ToPerson;
    }

    public boolean conflictsWith(Assignment other) {
        return target.equals(other.target) && period.overlaps(other.period);
    }
}
