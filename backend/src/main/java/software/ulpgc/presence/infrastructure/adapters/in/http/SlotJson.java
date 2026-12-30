package software.ulpgc.presence.infrastructure.adapters.in.http;

import software.ulpgc.presence.architecture.domain.schedule.TimeSlot;

import java.util.ArrayList;
import java.util.List;

record SlotJson(String start, String end) {
    static SlotJson from(TimeSlot slot) {
        return new SlotJson(slot.start().toString(), slot.end().toString());
    }

    static List<SlotJson> fromAll(List<TimeSlot> slots) {
        List<SlotJson> result = new ArrayList<>();
        for (TimeSlot slot : slots) result.add(from(slot));
        return result;
    }

    static List<TimeSlot> toDomain(List<SlotJson> slots) {
        List<TimeSlot> result = new ArrayList<>();
        for (SlotJson slot : slots) result.add(slot.toDomain());
        return result;
    }

    TimeSlot toDomain() {
        return TimeSlot.of(Fields.required(start, "start"), Fields.required(end, "end"));
    }
}
