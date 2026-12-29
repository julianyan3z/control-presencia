package software.ulpgc.presence.architecture.domain.schedule;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** An explicit list of duties without a weekly pattern, such as medical on-call work. */
public record OnCallSchedule(ScheduleInfo info, List<OnCallDuty> duties) implements Schedule {
    public OnCallSchedule {
        Objects.requireNonNull(info, "info");
        duties = duties.stream().sorted(Comparator.comparing(OnCallDuty::start)).toList();
        if (duties.isEmpty()) throw new IllegalArgumentException("At least one on-call duty is required");
        for (int i = 1; i < duties.size(); i++) {
            if (duties.get(i).start().isBefore(duties.get(i - 1).end())) {
                throw new IllegalArgumentException("On-call duties cannot overlap");
            }
        }
    }

    @Override
    public List<PlannedInterval> plannedOn(LocalDate date) {
        return duties.stream()
                .filter(duty -> duty.workday().equals(date))
                .map(OnCallDuty::toPlannedInterval)
                .toList();
    }
}
