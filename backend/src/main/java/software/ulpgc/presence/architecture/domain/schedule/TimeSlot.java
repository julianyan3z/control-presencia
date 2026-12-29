package software.ulpgc.presence.architecture.domain.schedule;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;

/** A daily time range. When the end is not after the start, it finishes on the following day. */
public record TimeSlot(LocalTime start, LocalTime end) {
    public TimeSlot {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        if (start.equals(end)) throw new IllegalArgumentException("A time slot cannot start and end at the same time");
    }

    public static TimeSlot of(String start, String end) {
        return new TimeSlot(LocalTime.parse(start), LocalTime.parse(end));
    }

    public boolean isOvernight() {
        return end.isBefore(start);
    }

    public PlannedInterval on(LocalDate date) {
        LocalDateTime endsAt = (isOvernight() ? date.plusDays(1) : date).atTime(end);
        return PlannedInterval.required(date, date.atTime(start), endsAt);
    }
}
