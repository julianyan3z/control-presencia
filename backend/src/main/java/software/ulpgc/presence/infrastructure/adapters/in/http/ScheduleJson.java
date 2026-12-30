package software.ulpgc.presence.infrastructure.adapters.in.http;

import software.ulpgc.presence.architecture.domain.schedule.ContinuousSchedule;
import software.ulpgc.presence.architecture.domain.schedule.OnCallDuty;
import software.ulpgc.presence.architecture.domain.schedule.OnCallMode;
import software.ulpgc.presence.architecture.domain.schedule.OnCallSchedule;
import software.ulpgc.presence.architecture.domain.schedule.RotatingShiftSchedule;
import software.ulpgc.presence.architecture.domain.schedule.Schedule;
import software.ulpgc.presence.architecture.domain.schedule.ScheduleInfo;
import software.ulpgc.presence.architecture.domain.schedule.Shift;
import software.ulpgc.presence.architecture.domain.schedule.SplitSchedule;
import software.ulpgc.presence.architecture.domain.schedule.TimeSlot;

import java.time.DayOfWeek;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static software.ulpgc.presence.infrastructure.adapters.in.http.Fields.required;

/** JSON form of every kind of schedule. Each type only uses its own fields. */
record ScheduleJson(String id, Type type, String name, Integer toleranceMinutes, Boolean worksOnHolidays,
                    List<String> days, List<SlotJson> slots,
                    String cycleStart, List<ShiftJson> shifts, List<DutyJson> duties) {
    enum Type { CONTINUOUS, SPLIT, ROTATING, ON_CALL }

    record SlotJson(String start, String end) {
        static SlotJson from(TimeSlot slot) {
            return new SlotJson(slot.start().toString(), slot.end().toString());
        }

        TimeSlot toDomain() {
            return TimeSlot.of(required(start, "start"), required(end, "end"));
        }
    }

    /** A shift without hours is a day off. */
    record ShiftJson(String name, String start, String end) {
        static ShiftJson from(Shift shift) {
            return new ShiftJson(shift.name(),
                    shift.slot().map(slot -> slot.start().toString()).orElse(null),
                    shift.slot().map(slot -> slot.end().toString()).orElse(null));
        }

        Shift toDomain() {
            return start == null && end == null
                    ? Shift.dayOff()
                    : Shift.work(name, new SlotJson(start, end).toDomain());
        }
    }

    record DutyJson(String start, Integer durationMinutes, String mode) {
        static DutyJson from(OnCallDuty duty) {
            return new DutyJson(duty.start().toString(), (int) duty.duration().toMinutes(), duty.mode().name());
        }

        OnCallDuty toDomain() {
            return new OnCallDuty(Fields.dateTime(start, "start"),
                    Duration.ofMinutes(required(durationMinutes, "durationMinutes")),
                    Fields.option(OnCallMode.class, mode, "mode"));
        }
    }

    static ScheduleJson from(Schedule schedule) {
        return switch (schedule) {
            case ContinuousSchedule it -> weekly(it.info(), Type.CONTINUOUS, it.days(), List.of(it.slot()));
            case SplitSchedule it -> weekly(it.info(), Type.SPLIT, it.days(), it.slots());
            case RotatingShiftSchedule it -> json(it.info(), Type.ROTATING, null, null,
                    it.cycleStart().toString(), it.cycle().stream().map(ShiftJson::from).toList(), null);
            case OnCallSchedule it -> json(it.info(), Type.ON_CALL, null, null,
                    null, null, it.duties().stream().map(DutyJson::from).toList());
        };
    }

    Schedule toDomain() {
        ScheduleInfo info = new ScheduleInfo(id, name,
                required(toleranceMinutes, "toleranceMinutes"), required(worksOnHolidays, "worksOnHolidays"));
        return switch (required(type, "type")) {
            case CONTINUOUS -> new ContinuousSchedule(info, workingDays(), onlySlot());
            case SPLIT -> new SplitSchedule(info, workingDays(), timeSlots());
            case ROTATING -> new RotatingShiftSchedule(info, Fields.date(cycleStart, "cycleStart"),
                    required(shifts, "shifts").stream().map(ShiftJson::toDomain).toList());
            case ON_CALL -> new OnCallSchedule(info,
                    required(duties, "duties").stream().map(DutyJson::toDomain).toList());
        };
    }

    private Set<DayOfWeek> workingDays() {
        return required(days, "days").stream()
                .map(day -> Fields.option(DayOfWeek.class, day, "days"))
                .collect(Collectors.toSet());
    }

    private List<TimeSlot> timeSlots() {
        return required(slots, "slots").stream().map(SlotJson::toDomain).toList();
    }

    private TimeSlot onlySlot() {
        List<TimeSlot> timeSlots = timeSlots();
        if (timeSlots.size() != 1) throw new IllegalArgumentException("A continuous schedule needs exactly one slot");
        return timeSlots.getFirst();
    }

    private static ScheduleJson weekly(ScheduleInfo info, Type type, Collection<DayOfWeek> days, List<TimeSlot> slots) {
        return json(info, type, days.stream().sorted().map(DayOfWeek::name).toList(),
                slots.stream().map(SlotJson::from).toList(), null, null, null);
    }

    private static ScheduleJson json(ScheduleInfo info, Type type, List<String> days, List<SlotJson> slots,
                                     String cycleStart, List<ShiftJson> shifts, List<DutyJson> duties) {
        return new ScheduleJson(info.id(), type, info.name(), info.toleranceMinutes(), info.worksOnHolidays(),
                days, slots, cycleStart, shifts, duties);
    }
}
