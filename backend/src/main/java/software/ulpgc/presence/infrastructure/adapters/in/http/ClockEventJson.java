package software.ulpgc.presence.infrastructure.adapters.in.http;

import software.ulpgc.presence.architecture.domain.attendance.ClockEvent;

record ClockEventJson(String personId, String type, String at, String origin) {
    static ClockEventJson from(ClockEvent event) {
        return new ClockEventJson(event.personId(), event.type().name(), event.at().toString(), event.origin().name());
    }
}
