package software.ulpgc.presence.architecture.domain.schedule;

import java.util.Optional;

/** One day of a rotation: either a named work shift or a day off. */
public record Shift(String name, Optional<TimeSlot> slot) {
    public Shift {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Shift name is required");
    }

    public static Shift work(String name, TimeSlot slot) {
        return new Shift(name, Optional.of(slot));
    }

    public static Shift dayOff() {
        return new Shift("Off", Optional.empty());
    }
}
