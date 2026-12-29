package software.ulpgc.presence.architecture.domain.schedule;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

/** A cycle of shifts that repeats from its start date regardless of the weekday, such as a hospital ward. */
public record RotatingShiftSchedule(ScheduleInfo info, LocalDate cycleStart, List<Shift> cycle) implements Schedule {
    public RotatingShiftSchedule {
        Objects.requireNonNull(info, "info");
        Objects.requireNonNull(cycleStart, "cycleStart");
        cycle = List.copyOf(cycle);
        if (cycle.stream().allMatch(shift -> shift.slot().isEmpty())) {
            throw new IllegalArgumentException("A rotation needs at least one work shift");
        }
    }

    public Shift shiftOn(LocalDate date) {
        long elapsedDays = ChronoUnit.DAYS.between(cycleStart, date);
        return cycle.get(Math.floorMod(elapsedDays, cycle.size()));
    }

    @Override
    public List<PlannedInterval> plannedOn(LocalDate date) {
        if (date.isBefore(cycleStart)) return List.of();
        return shiftOn(date).slot().map(slot -> slot.on(date)).stream().toList();
    }
}
