package software.ulpgc.presence.architecture.domain.attendance;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

/** The time between clocking in and out. It stays open until the person clocks out. */
public record WorkSession(LocalDateTime start, Optional<LocalDateTime> end) {
    public boolean isOpen() {
        return end.isEmpty();
    }

    public Duration worked() {
        return end.map(finish -> Duration.between(start, finish)).orElse(Duration.ZERO);
    }
}
