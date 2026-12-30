package software.ulpgc.presence.architecture.domain.attendance;

import software.ulpgc.presence.architecture.domain.attendance.ClockEventRejectedException.Reason;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static software.ulpgc.presence.architecture.domain.attendance.ClockEvent.Type.IN;
import static software.ulpgc.presence.architecture.domain.attendance.ClockEvent.Type.OUT;

/**
 * The clock events of one person in chronological order.
 * In and out alternate, except when someone forgot to clock out and starts a new session later.
 */
public final class TimeSheet {
    private static final Duration DUPLICATE_WINDOW = Duration.ofMinutes(1);
    private static final Duration FORGOTTEN_CLOCK_OUT = Duration.ofHours(12);

    private final String personId;
    private final List<ClockEvent> events = new ArrayList<>();

    public TimeSheet(String personId) {
        this.personId = personId;
    }

    public void register(ClockEvent event) {
        if (!event.personId().equals(personId)) {
            throw new IllegalArgumentException("The clock event belongs to another person");
        }
        rejectionOf(event).ifPresent(reason -> {
            throw new ClockEventRejectedException(reason);
        });
        events.add(event);
    }

    public boolean isPresent() {
        return !events.isEmpty() && events.getLast().type() == IN;
    }

    public List<WorkSession> sessions() {
        List<WorkSession> sessions = new ArrayList<>();
        for (int i = 0; i < events.size(); i++) {
            if (events.get(i).type() == IN) sessions.add(new WorkSession(events.get(i).at(), clockOutAfter(i)));
        }
        return sessions;
    }

    public Duration worked() {
        return sessions().stream().map(WorkSession::worked).reduce(Duration.ZERO, Duration::plus);
    }

    private Optional<LocalDateTime> clockOutAfter(int index) {
        return events.stream().skip(index + 1).limit(1)
                .filter(next -> next.type() == OUT)
                .map(ClockEvent::at)
                .findFirst();
    }

    private Optional<Reason> rejectionOf(ClockEvent event) {
        if (!events.isEmpty()) {
            ClockEvent last = events.getLast();
            Duration elapsed = Duration.between(last.at(), event.at());
            if (event.type() == last.type() && elapsed.abs().compareTo(DUPLICATE_WINDOW) < 0) {
                return Optional.of(Reason.DUPLICATED);
            }
            if (!elapsed.isPositive()) return Optional.of(Reason.OUT_OF_ORDER);
        }
        if (event.type() == IN) return isWorkingAt(event.at()) ? Optional.of(Reason.ALREADY_CLOCKED_IN) : Optional.empty();
        return isPresent() ? Optional.empty() : Optional.of(Reason.NOT_CLOCKED_IN);
    }

    private boolean isWorkingAt(LocalDateTime moment) {
        return isPresent() && Duration.between(events.getLast().at(), moment).compareTo(FORGOTTEN_CLOCK_OUT) < 0;
    }
}
