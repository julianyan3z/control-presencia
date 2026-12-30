package software.ulpgc.presence.architecture.domain.calendar;

import java.time.LocalDate;
import java.util.Objects;

public record Holiday(LocalDate date, String name) {
    public Holiday {
        Objects.requireNonNull(date, "date");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Holiday name is required");
    }
}
