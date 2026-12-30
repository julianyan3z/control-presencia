package software.ulpgc.presence.infrastructure.adapters.out.sqlite;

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
import software.ulpgc.presence.architecture.ports.out.ScheduleRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Stores the common data of every schedule in one table and the details of each type in their own. */
public final class SqliteScheduleRepository implements ScheduleRepository {
    private final SqliteDatabase database;

    public SqliteScheduleRepository(SqliteDatabase database) {
        this.database = database;
    }

    @Override
    public void add(Schedule schedule) {
        database.transaction(() -> insert(schedule));
    }

    @Override
    public Optional<Schedule> findById(String id) {
        return database.query("SELECT * FROM schedules WHERE id = ?", this::toSchedule, id).stream().findFirst();
    }

    @Override
    public List<Schedule> findAll() {
        return database.query("SELECT * FROM schedules ORDER BY id", this::toSchedule);
    }

    private void insert(Schedule schedule) {
        switch (schedule) {
            case ContinuousSchedule continuous -> insertContinuous(continuous);
            case SplitSchedule split -> insertSplit(split);
            case RotatingShiftSchedule rotating -> insertRotating(rotating);
            case OnCallSchedule onCall -> insertOnCall(onCall);
        }
    }

    private void insertContinuous(ContinuousSchedule schedule) {
        addSchedule(schedule.info(), "CONTINUOUS", null);
        addDaysAndSlots(schedule.info().id(), schedule.days(), List.of(schedule.slot()));
    }

    private void insertSplit(SplitSchedule schedule) {
        addSchedule(schedule.info(), "SPLIT", null);
        addDaysAndSlots(schedule.info().id(), schedule.days(), schedule.slots());
    }

    private void insertRotating(RotatingShiftSchedule schedule) {
        addSchedule(schedule.info(), "ROTATING", schedule.cycleStart());
        addShifts(schedule.info().id(), schedule.cycle());
    }

    private void insertOnCall(OnCallSchedule schedule) {
        addSchedule(schedule.info(), "ON_CALL", null);
        addDuties(schedule.info().id(), schedule.duties());
    }

    private void addSchedule(ScheduleInfo info, String type, LocalDate cycleStart) {
        database.execute("INSERT INTO schedules VALUES (?, ?, ?, ?, ?, ?)", info.id(), type, info.name(),
                info.toleranceMinutes(), info.worksOnHolidays(), cycleStart == null ? null : cycleStart.toString());
    }

    private void addDaysAndSlots(String id, Set<DayOfWeek> days, List<TimeSlot> slots) {
        days.forEach(day -> database.execute("INSERT INTO schedule_days VALUES (?, ?)", id, day.name()));
        for (int i = 0; i < slots.size(); i++) {
            database.execute("INSERT INTO schedule_slots VALUES (?, ?, ?, ?)",
                    id, i, slots.get(i).start().toString(), slots.get(i).end().toString());
        }
    }

    private void addShifts(String id, List<Shift> cycle) {
        for (int i = 0; i < cycle.size(); i++) {
            Shift shift = cycle.get(i);
            database.execute("INSERT INTO rotation_shifts VALUES (?, ?, ?, ?, ?)", id, i, shift.name(),
                    shift.slot().map(slot -> slot.start().toString()).orElse(null),
                    shift.slot().map(slot -> slot.end().toString()).orElse(null));
        }
    }

    private void addDuties(String id, List<OnCallDuty> duties) {
        duties.forEach(duty -> database.execute("INSERT INTO on_call_duties VALUES (?, ?, ?, ?)",
                id, duty.start().toString(), duty.duration().toString(), duty.mode().name()));
    }

    private Schedule toSchedule(ResultSet row) throws SQLException {
        ScheduleInfo info = new ScheduleInfo(row.getString("id"), row.getString("name"),
                row.getInt("tolerance_minutes"), row.getBoolean("works_on_holidays"));
        return switch (row.getString("type")) {
            case "CONTINUOUS" -> new ContinuousSchedule(info, daysOf(info.id()), slotsOf(info.id()).getFirst());
            case "SPLIT" -> new SplitSchedule(info, daysOf(info.id()), slotsOf(info.id()));
            case "ROTATING" -> new RotatingShiftSchedule(info,
                    LocalDate.parse(row.getString("cycle_start")), cycleOf(info.id()));
            case "ON_CALL" -> new OnCallSchedule(info, dutiesOf(info.id()));
            default -> throw new IllegalStateException("Unknown schedule type: " + row.getString("type"));
        };
    }

    private Set<DayOfWeek> daysOf(String id) {
        return Set.copyOf(database.query("SELECT day FROM schedule_days WHERE schedule_id = ?",
                row -> DayOfWeek.valueOf(row.getString("day")), id));
    }

    private List<TimeSlot> slotsOf(String id) {
        return database.query("SELECT * FROM schedule_slots WHERE schedule_id = ? ORDER BY position",
                SqliteScheduleRepository::toSlot, id);
    }

    private List<Shift> cycleOf(String id) {
        return database.query("SELECT * FROM rotation_shifts WHERE schedule_id = ? ORDER BY position",
                row -> row.getString("start_time") == null
                        ? Shift.dayOff()
                        : Shift.work(row.getString("name"), toSlot(row)), id);
    }

    private List<OnCallDuty> dutiesOf(String id) {
        return database.query("SELECT * FROM on_call_duties WHERE schedule_id = ?",
                row -> new OnCallDuty(LocalDateTime.parse(row.getString("starts_at")),
                        Duration.parse(row.getString("duration")), OnCallMode.valueOf(row.getString("mode"))), id);
    }

    private static TimeSlot toSlot(ResultSet row) throws SQLException {
        return TimeSlot.of(row.getString("start_time"), row.getString("end_time"));
    }
}
