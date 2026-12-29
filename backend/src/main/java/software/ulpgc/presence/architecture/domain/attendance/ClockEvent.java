package software.ulpgc.presence.architecture.domain.attendance;

import java.time.LocalDateTime;
import java.util.Objects;

/** A person clocking in or out at a given moment. */
public record ClockEvent(String personId, Type type, LocalDateTime at, Origin origin) {
    public enum Type { IN, OUT }

    public enum Origin { WEB, MANUAL }

    public ClockEvent {
        if (personId == null || personId.isBlank()) throw new IllegalArgumentException("Person id is required");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(origin, "origin");
    }
}
