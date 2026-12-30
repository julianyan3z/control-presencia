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

    public static TimeSheet of(String personId, List<ClockEvent> events) {
        TimeSheet timeSheet = new TimeSheet(personId);
        for (ClockEvent event : events) timeSheet.register(event);
        return timeSheet;
    }

    public void register(ClockEvent event) {
        if (!event.personId().equals(personId)) {
            throw new IllegalArgumentException("The clock event belongs to another person");
        }
        if (!events.isEmpty()) checkAgainstLast(event);
        if (event.type() == IN) checkClockIn(event);
        else checkClockOut();
        events.add(event);
    }

    public boolean isPresent() {
        return !events.isEmpty() && events.getLast().type() == IN;
    }

    public List<WorkSession> sessions() {
        List<WorkSession> sessions = new ArrayList<>();
        for (int i = 0; i < events.size(); i++) {
            if (events.get(i).type() == IN) sessions.add(sessionStartingAt(i));
        }
        return sessions;
    }

    public Duration worked() {
        Duration total = Duration.ZERO;
        for (WorkSession session : sessions()) total = total.plus(session.worked());
        return total;
    }

    private WorkSession sessionStartingAt(int index) {
        LocalDateTime start = events.get(index).at();
        boolean hasClockOut = index + 1 < events.size() && events.get(index + 1).type() == OUT;
        return hasClockOut
                ? new WorkSession(start, Optional.of(events.get(index + 1).at()))
                : new WorkSession(start, Optional.empty());
    }

    private void checkAgainstLast(ClockEvent event) {
        ClockEvent last = events.getLast();
        Duration elapsed = Duration.between(last.at(), event.at());
        if (event.type() == last.type() && elapsed.abs().compareTo(DUPLICATE_WINDOW) < 0) reject(Reason.DUPLICATED);
        if (!elapsed.isPositive()) reject(Reason.OUT_OF_ORDER);
    }

    private void checkClockIn(ClockEvent event) {
        if (!isPresent()) return;
        Duration inside = Duration.between(events.getLast().at(), event.at());
        if (inside.compareTo(FORGOTTEN_CLOCK_OUT) < 0) reject(Reason.ALREADY_CLOCKED_IN);
    }

    private void checkClockOut() {
        if (!isPresent()) reject(Reason.NOT_CLOCKED_IN);
    }

    private static void reject(Reason reason) {
        throw new ClockEventRejectedException(reason);
    }
}
