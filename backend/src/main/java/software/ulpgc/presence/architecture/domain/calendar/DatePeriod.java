package software.ulpgc.presence.architecture.domain.calendar;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** A range of dates with both ends included. Without an end it stays open. */
public record DatePeriod(LocalDate from, Optional<LocalDate> to) {
    public DatePeriod {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (to.isPresent() && to.get().isBefore(from)) {
            throw new IllegalArgumentException("A period cannot end before it starts");
        }
    }

    public static DatePeriod between(LocalDate from, LocalDate to) {
        return new DatePeriod(from, Optional.of(to));
    }

    public static DatePeriod since(LocalDate from) {
        return new DatePeriod(from, Optional.empty());
    }

    public boolean contains(LocalDate date) {
        return !date.isBefore(from) && !date.isAfter(lastDate());
    }

    public boolean overlaps(DatePeriod other) {
        return !from.isAfter(other.lastDate()) && !other.from.isAfter(lastDate());
    }

    private LocalDate lastDate() {
        return to.orElse(LocalDate.MAX);
    }
}
