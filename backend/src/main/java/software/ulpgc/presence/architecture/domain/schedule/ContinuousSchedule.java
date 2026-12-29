package software.ulpgc.presence.architecture.domain.schedule;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** A single uninterrupted slot on fixed weekdays, such as an office. */
public record ContinuousSchedule(ScheduleInfo info, Set<DayOfWeek> days, TimeSlot slot) implements Schedule {
    public ContinuousSchedule {
        Objects.requireNonNull(info, "info");
        Objects.requireNonNull(slot, "slot");
        days = Set.copyOf(days);
        if (days.isEmpty()) throw new IllegalArgumentException("At least one working day is required");
    }

    @Override
    public List<PlannedInterval> plannedOn(LocalDate date) {
        return days.contains(date.getDayOfWeek()) ? List.of(slot.on(date)) : List.of();
    }
}
