package software.ulpgc.presence.architecture.domain.attendance;

import software.ulpgc.presence.architecture.domain.attendance.ClockEventRejectedException.Reason;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static software.ulpgc.presence.architecture.domain.attendance.ClockEvent.Type.IN;

/** The clock events of one person in chronological order, always alternating between in and out. */
public final class TimeSheet {
    private static final Duration DUPLICATE_WINDOW = Duration.ofMinutes(1);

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
        for (int i = 0; i < events.size(); i += 2) {
            Optional<ClockEvent> out = i + 1 < events.size() ? Optional.of(events.get(i + 1)) : Optional.empty();
            sessions.add(new WorkSession(events.get(i).at(), out.map(ClockEvent::at)));
        }
        return sessions;
    }

    public Duration worked() {
        return sessions().stream().map(WorkSession::worked).reduce(Duration.ZERO, Duration::plus);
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
        if (event.type() == IN) return isPresent() ? Optional.of(Reason.ALREADY_CLOCKED_IN) : Optional.empty();
        return isPresent() ? Optional.empty() : Optional.of(Reason.NOT_CLOCKED_IN);
    }
}
