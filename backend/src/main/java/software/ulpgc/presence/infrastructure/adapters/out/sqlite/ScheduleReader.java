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

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/** Rebuilds a schedule from its row and the tables with the details of its type. */
final class ScheduleReader {
    private final SqliteDatabase database;

    ScheduleReader(SqliteDatabase database) {
        this.database = database;
    }

    Schedule read(ResultSet row) throws SQLException {
        ScheduleInfo info = readInfo(row);
        String type = row.getString("type");
        return switch (type) {
            case "CONTINUOUS" -> new ContinuousSchedule(info, daysOf(info.id()), slotsOf(info.id()).getFirst());
            case "SPLIT" -> new SplitSchedule(info, daysOf(info.id()), slotsOf(info.id()));
            case "ROTATING" -> new RotatingShiftSchedule(info,
                    LocalDate.parse(row.getString("cycle_start")), shiftsOf(info.id()));
            case "ON_CALL" -> new OnCallSchedule(info, dutiesOf(info.id()));
            default -> throw new IllegalStateException("Unknown schedule type: " + type);
        };
    }

    private static ScheduleInfo readInfo(ResultSet row) throws SQLException {
        return new ScheduleInfo(row.getString("id"), row.getString("name"),
                row.getInt("tolerance_minutes"), row.getBoolean("works_on_holidays"));
    }

    private Set<DayOfWeek> daysOf(String scheduleId) {
        List<DayOfWeek> days = database.query("SELECT day FROM schedule_days WHERE schedule_id = ?",
                row -> DayOfWeek.valueOf(row.getString("day")), scheduleId);
        return Set.copyOf(days);
    }

    private List<TimeSlot> slotsOf(String scheduleId) {
        return database.query("SELECT * FROM schedule_slots WHERE schedule_id = ? ORDER BY position",
                ScheduleReader::readSlot, scheduleId);
    }

    private List<Shift> shiftsOf(String scheduleId) {
        return database.query("SELECT * FROM rotation_shifts WHERE schedule_id = ? ORDER BY position",
                ScheduleReader::readShift, scheduleId);
    }

    private List<OnCallDuty> dutiesOf(String scheduleId) {
        return database.query("SELECT * FROM on_call_duties WHERE schedule_id = ?",
                ScheduleReader::readDuty, scheduleId);
    }

    private static TimeSlot readSlot(ResultSet row) throws SQLException {
        return TimeSlot.of(row.getString("start_time"), row.getString("end_time"));
    }

    private static Shift readShift(ResultSet row) throws SQLException {
        if (row.getString("start_time") == null) return Shift.dayOff();
        return Shift.work(row.getString("name"), readSlot(row));
    }

    private static OnCallDuty readDuty(ResultSet row) throws SQLException {
        return new OnCallDuty(LocalDateTime.parse(row.getString("starts_at")),
                Duration.parse(row.getString("duration")), OnCallMode.valueOf(row.getString("mode")));
    }
}
