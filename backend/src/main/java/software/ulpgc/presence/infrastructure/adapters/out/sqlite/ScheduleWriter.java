package software.ulpgc.presence.infrastructure.adapters.out.sqlite;

import software.ulpgc.presence.architecture.domain.schedule.ContinuousSchedule;
import software.ulpgc.presence.architecture.domain.schedule.OnCallDuty;
import software.ulpgc.presence.architecture.domain.schedule.OnCallSchedule;
import software.ulpgc.presence.architecture.domain.schedule.RotatingShiftSchedule;
import software.ulpgc.presence.architecture.domain.schedule.Schedule;
import software.ulpgc.presence.architecture.domain.schedule.ScheduleInfo;
import software.ulpgc.presence.architecture.domain.schedule.Shift;
import software.ulpgc.presence.architecture.domain.schedule.SplitSchedule;
import software.ulpgc.presence.architecture.domain.schedule.TimeSlot;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/** Inserts a schedule: first the common data and then the details of its type. */
final class ScheduleWriter {
    private final SqliteDatabase database;

    ScheduleWriter(SqliteDatabase database) {
        this.database = database;
    }

    void insert(Schedule schedule) {
        switch (schedule) {
            case ContinuousSchedule continuous -> insertContinuous(continuous);
            case SplitSchedule split -> insertSplit(split);
            case RotatingShiftSchedule rotating -> insertRotating(rotating);
            case OnCallSchedule onCall -> insertOnCall(onCall);
        }
    }

    private void insertContinuous(ContinuousSchedule schedule) {
        insertInfo(schedule.info(), "CONTINUOUS", null);
        insertDays(schedule.info().id(), schedule.days());
        insertSlots(schedule.info().id(), List.of(schedule.slot()));
    }

    private void insertSplit(SplitSchedule schedule) {
        insertInfo(schedule.info(), "SPLIT", null);
        insertDays(schedule.info().id(), schedule.days());
        insertSlots(schedule.info().id(), schedule.slots());
    }

    private void insertRotating(RotatingShiftSchedule schedule) {
        insertInfo(schedule.info(), "ROTATING", schedule.cycleStart());
        for (int i = 0; i < schedule.cycle().size(); i++) {
            insertShift(schedule.info().id(), i, schedule.cycle().get(i));
        }
    }

    private void insertOnCall(OnCallSchedule schedule) {
        insertInfo(schedule.info(), "ON_CALL", null);
        for (OnCallDuty duty : schedule.duties()) {
            database.execute("INSERT INTO on_call_duties VALUES (?, ?, ?, ?)", schedule.info().id(),
                    duty.start().toString(), duty.duration().toString(), duty.mode().name());
        }
    }

    private void insertInfo(ScheduleInfo info, String type, LocalDate cycleStart) {
        String cycleStartText = cycleStart == null ? null : cycleStart.toString();
        database.execute("INSERT INTO schedules VALUES (?, ?, ?, ?, ?, ?)", info.id(), type, info.name(),
                info.toleranceMinutes(), info.worksOnHolidays(), cycleStartText);
    }

    private void insertDays(String scheduleId, Set<DayOfWeek> days) {
        for (DayOfWeek day : days) {
            database.execute("INSERT INTO schedule_days VALUES (?, ?)", scheduleId, day.name());
        }
    }

    private void insertSlots(String scheduleId, List<TimeSlot> slots) {
        for (int i = 0; i < slots.size(); i++) {
            TimeSlot slot = slots.get(i);
            database.execute("INSERT INTO schedule_slots VALUES (?, ?, ?, ?)",
                    scheduleId, i, slot.start().toString(), slot.end().toString());
        }
    }

    private void insertShift(String scheduleId, int position, Shift shift) {
        String start = null;
        String end = null;
        if (shift.slot().isPresent()) {
            start = shift.slot().get().start().toString();
            end = shift.slot().get().end().toString();
        }
        database.execute("INSERT INTO rotation_shifts VALUES (?, ?, ?, ?, ?)",
                scheduleId, position, shift.name(), start, end);
    }
}
