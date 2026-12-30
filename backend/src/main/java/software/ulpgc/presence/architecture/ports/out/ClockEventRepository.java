package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.domain.attendance.ClockEvent;

import java.util.List;

/** Clock events can only be added, so the history stays auditable. */
public interface ClockEventRepository {
    void add(ClockEvent event);

    /** Returns the events of a person in the order they were registered. */
    List<ClockEvent> findByPerson(String personId);
}
