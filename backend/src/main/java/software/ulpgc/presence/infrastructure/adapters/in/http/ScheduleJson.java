package software.ulpgc.presence.infrastructure.adapters.in.http;

import software.ulpgc.presence.architecture.domain.schedule.ContinuousSchedule;
import software.ulpgc.presence.architecture.domain.schedule.OnCallSchedule;
import software.ulpgc.presence.architecture.domain.schedule.RotatingShiftSchedule;
import software.ulpgc.presence.architecture.domain.schedule.Schedule;
import software.ulpgc.presence.architecture.domain.schedule.ScheduleInfo;
import software.ulpgc.presence.architecture.domain.schedule.SplitSchedule;
import software.ulpgc.presence.architecture.domain.schedule.TimeSlot;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static software.ulpgc.presence.infrastructure.adapters.in.http.Fields.required;

/** JSON form of every kind of schedule. Each type only fills in its own fields. */
record ScheduleJson(String id, Type type, String name, Integer toleranceMinutes, Boolean worksOnHolidays,
                    List<String> days, List<SlotJson> slots,
                    String cycleStart, List<ShiftJson> shifts, List<DutyJson> duties) {
    enum Type { CONTINUOUS, SPLIT, ROTATING, ON_CALL }

    static ScheduleJson from(Schedule schedule) {
        return switch (schedule) {
            case ContinuousSchedule continuous -> weekly(continuous.info(), Type.CONTINUOUS,
                    continuous.days(), List.of(continuous.slot()));
            case SplitSchedule split -> weekly(split.info(), Type.SPLIT, split.days(), split.slots());
            case RotatingShiftSchedule rotating -> rotating(rotating);
            case OnCallSchedule onCall -> onCall(onCall);
        };
    }

    Schedule toDomain() {
        return switch (required(type, "type")) {
            case CONTINUOUS -> new ContinuousSchedule(info(), workingDays(), onlySlot());
            case SPLIT -> new SplitSchedule(info(), workingDays(), timeSlots());
            case ROTATING -> new RotatingShiftSchedule(info(), Fields.date(cycleStart, "cycleStart"),
                    ShiftJson.toDomain(required(shifts, "shifts")));
            case ON_CALL -> new OnCallSchedule(info(), DutyJson.toDomain(required(duties, "duties")));
        };
    }

    private static ScheduleJson weekly(ScheduleInfo info, Type type, Set<DayOfWeek> days, List<TimeSlot> slots) {
        return new ScheduleJson(info.id(), type, info.name(), info.toleranceMinutes(), info.worksOnHolidays(),
                namesOf(days), SlotJson.fromAll(slots), null, null, null);
    }

    private static ScheduleJson rotating(RotatingShiftSchedule schedule) {
        ScheduleInfo info = schedule.info();
        return new ScheduleJson(info.id(), Type.ROTATING, info.name(), info.toleranceMinutes(), info.worksOnHolidays(),
                null, null, schedule.cycleStart().toString(), ShiftJson.fromAll(schedule.cycle()), null);
    }

    private static ScheduleJson onCall(OnCallSchedule schedule) {
        ScheduleInfo info = schedule.info();
        return new ScheduleJson(info.id(), Type.ON_CALL, info.name(), info.toleranceMinutes(), info.worksOnHolidays(),
                null, null, null, null, DutyJson.fromAll(schedule.duties()));
    }

    private static List<String> namesOf(Set<DayOfWeek> days) {
        List<String> names = new ArrayList<>();
        for (DayOfWeek day : DayOfWeek.values()) {
            if (days.contains(day)) names.add(day.name());
        }
        return names;
    }

    private ScheduleInfo info() {
        return new ScheduleInfo(id, name,
                required(toleranceMinutes, "toleranceMinutes"), required(worksOnHolidays, "worksOnHolidays"));
    }

    private Set<DayOfWeek> workingDays() {
        Set<DayOfWeek> result = EnumSet.noneOf(DayOfWeek.class);
        for (String day : required(days, "days")) result.add(Fields.option(DayOfWeek.class, day, "days"));
        return result;
    }

    private List<TimeSlot> timeSlots() {
        return SlotJson.toDomain(required(slots, "slots"));
    }

    private TimeSlot onlySlot() {
        List<TimeSlot> timeSlots = timeSlots();
        if (timeSlots.size() != 1) throw new IllegalArgumentException("A continuous schedule needs exactly one slot");
        return timeSlots.getFirst();
    }
}
