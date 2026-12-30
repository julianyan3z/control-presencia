package software.ulpgc.presence.architecture.domain.calendar;

import software.ulpgc.presence.architecture.domain.schedule.TimeSlot;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** Replaces the usual schedule of a person during a period. Without slots, the person is off. */
public record ScheduleException(String id, String personId, DatePeriod period, String reason, List<TimeSlot> slots) {
    public ScheduleException {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Exception id is required");
        if (personId == null || personId.isBlank()) throw new IllegalArgumentException("Person id is required");
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("Exception reason is required");
        Objects.requireNonNull(period, "period");
        slots = List.copyOf(slots);
    }

    public boolean appliesTo(Person person, LocalDate date) {
        return personId.equals(person.id()) && period.contains(date);
    }

    public boolean conflictsWith(ScheduleException other) {
        return personId.equals(other.personId) && period.overlaps(other.period);
    }
}
