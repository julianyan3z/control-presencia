package software.ulpgc.presence.architecture.domain.schedule;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/** Work expected on a concrete date. It belongs to the workday on which it starts, even if it crosses midnight. */
public record PlannedInterval(LocalDate workday, LocalDateTime start, LocalDateTime end, boolean attendanceRequired) {
    public PlannedInterval {
        Objects.requireNonNull(workday, "workday");
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        if (!end.isAfter(start)) throw new IllegalArgumentException("A planned interval must end after it starts");
    }

    public static PlannedInterval required(LocalDate workday, LocalDateTime start, LocalDateTime end) {
        return new PlannedInterval(workday, start, end, true);
    }

    public static PlannedInterval onCall(LocalDate workday, LocalDateTime start, LocalDateTime end) {
        return new PlannedInterval(workday, start, end, false);
    }

    public Duration duration() {
        return Duration.between(start, end);
    }
}
