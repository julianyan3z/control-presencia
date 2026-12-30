package software.ulpgc.presence.infrastructure.adapters.in.http;

import software.ulpgc.presence.architecture.domain.schedule.Shift;

import java.util.ArrayList;
import java.util.List;

/** One day of a rotation. Without hours it is a day off. */
record ShiftJson(String name, String start, String end) {
    static List<ShiftJson> fromAll(List<Shift> shifts) {
        List<ShiftJson> result = new ArrayList<>();
        for (Shift shift : shifts) result.add(from(shift));
        return result;
    }

    static List<Shift> toDomain(List<ShiftJson> shifts) {
        List<Shift> result = new ArrayList<>();
        for (ShiftJson shift : shifts) result.add(shift.toDomain());
        return result;
    }

    private static ShiftJson from(Shift shift) {
        if (shift.slot().isEmpty()) return new ShiftJson(shift.name(), null, null);
        SlotJson slot = SlotJson.from(shift.slot().get());
        return new ShiftJson(shift.name(), slot.start(), slot.end());
    }

    private Shift toDomain() {
        if (start == null && end == null) return Shift.dayOff();
        return Shift.work(name, new SlotJson(start, end).toDomain());
    }
}
