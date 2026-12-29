package software.ulpgc.presence.architecture.domain.schedule;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Two or more slots separated by a break on fixed weekdays, such as a shop or a restaurant. */
public record SplitSchedule(ScheduleInfo info, Set<DayOfWeek> days, List<TimeSlot> slots) implements Schedule {
    public SplitSchedule {
        Objects.requireNonNull(info, "info");
        days = Set.copyOf(days);
        slots = List.copyOf(slots);
        if (days.isEmpty()) throw new IllegalArgumentException("At least one working day is required");
        if (slots.size() < 2) throw new IllegalArgumentException("A split schedule needs at least two slots");
        requireBreakBetween(slots);
    }

    @Override
    public List<PlannedInterval> plannedOn(LocalDate date) {
        return days.contains(date.getDayOfWeek())
                ? slots.stream().map(slot -> slot.on(date)).toList()
                : List.of();
    }

    private static void requireBreakBetween(List<TimeSlot> slots) {
        for (int i = 1; i < slots.size(); i++) {
            TimeSlot previous = slots.get(i - 1);
            if (previous.isOvernight() || !slots.get(i).start().isAfter(previous.end())) {
                throw new IllegalArgumentException("Slots must be in order and separated by a break");
            }
        }
        TimeSlot last = slots.getLast();
        if (last.isOvernight() && last.end().isAfter(slots.getFirst().start())) {
            throw new IllegalArgumentException("The last slot overlaps the first one of the next day");
        }
    }
}
