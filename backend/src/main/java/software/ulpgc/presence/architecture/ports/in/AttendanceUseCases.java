package software.ulpgc.presence.architecture.ports.in;

import software.ulpgc.presence.architecture.domain.attendance.ClockEvent;

public interface AttendanceUseCases {
    ClockEvent register(String personId, ClockEvent.Type type, ClockEvent.Origin origin);

    boolean isPresent(String personId);
}
