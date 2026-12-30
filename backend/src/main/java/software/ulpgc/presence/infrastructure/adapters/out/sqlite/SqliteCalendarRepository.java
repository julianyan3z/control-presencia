package software.ulpgc.presence.infrastructure.adapters.out.sqlite;

import software.ulpgc.presence.architecture.domain.calendar.Assignment;
import software.ulpgc.presence.architecture.domain.calendar.AssignmentTarget;
import software.ulpgc.presence.architecture.domain.calendar.AssignmentTarget.ToGroup;
import software.ulpgc.presence.architecture.domain.calendar.AssignmentTarget.ToPerson;
import software.ulpgc.presence.architecture.domain.calendar.DatePeriod;
import software.ulpgc.presence.architecture.domain.calendar.Holiday;
import software.ulpgc.presence.architecture.domain.calendar.ScheduleException;
import software.ulpgc.presence.architecture.domain.calendar.WorkCalendar;
import software.ulpgc.presence.architecture.domain.schedule.Schedule;
import software.ulpgc.presence.architecture.domain.schedule.TimeSlot;
import software.ulpgc.presence.architecture.ports.out.CalendarRepository;
import software.ulpgc.presence.architecture.ports.out.ScheduleRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class SqliteCalendarRepository implements CalendarRepository {
    private final SqliteDatabase database;
    private final ScheduleRepository schedules;

    public SqliteCalendarRepository(SqliteDatabase database, ScheduleRepository schedules) {
        this.database = database;
        this.schedules = schedules;
    }

    @Override
    public WorkCalendar current() {
        return new WorkCalendar(assignments(), holidayDates(), exceptions());
    }

    @Override
    public void addAssignment(Assignment assignment) {
        String personId = assignment.target() instanceof ToPerson person ? person.personId() : null;
        String group = assignment.target() instanceof ToGroup team ? team.group() : null;
        database.execute("INSERT INTO assignments VALUES (?, ?, ?, ?, ?, ?)",
                assignment.id(), assignment.schedule().info().id(), personId, group,
                assignment.period().from().toString(), endOf(assignment.period()));
    }

    @Override
    public void addHoliday(Holiday holiday) {
        database.execute("INSERT INTO holidays VALUES (?, ?)", holiday.date().toString(), holiday.name());
    }

    @Override
    public List<Holiday> holidays() {
        return database.query("SELECT * FROM holidays ORDER BY date",
                row -> new Holiday(LocalDate.parse(row.getString("date")), row.getString("name")));
    }

    @Override
    public void addException(ScheduleException exception) {
        database.transaction(() -> {
            database.execute("INSERT INTO schedule_exceptions VALUES (?, ?, ?, ?, ?)",
                    exception.id(), exception.personId(), exception.period().from().toString(),
                    endOf(exception.period()), exception.reason());
            for (int i = 0; i < exception.slots().size(); i++) {
                TimeSlot slot = exception.slots().get(i);
                database.execute("INSERT INTO exception_slots VALUES (?, ?, ?, ?)",
                        exception.id(), i, slot.start().toString(), slot.end().toString());
            }
        });
    }

    private List<Assignment> assignments() {
        Map<String, Schedule> schedulesById = schedules.findAll().stream()
                .collect(Collectors.toMap(schedule -> schedule.info().id(), Function.identity()));
        return database.query("SELECT * FROM assignments ORDER BY rowid", row -> new Assignment(
                row.getString("id"), schedulesById.get(row.getString("schedule_id")), toTarget(row), toPeriod(row)));
    }

    private Set<LocalDate> holidayDates() {
        return holidays().stream().map(Holiday::date).collect(Collectors.toSet());
    }

    private List<ScheduleException> exceptions() {
        return database.query("SELECT * FROM schedule_exceptions ORDER BY rowid", row -> new ScheduleException(
                row.getString("id"), row.getString("person_id"), toPeriod(row),
                row.getString("reason"), slotsOf(row.getString("id"))));
    }

    private List<TimeSlot> slotsOf(String exceptionId) {
        return database.query("SELECT * FROM exception_slots WHERE exception_id = ? ORDER BY position",
                row -> TimeSlot.of(row.getString("start_time"), row.getString("end_time")), exceptionId);
    }

    private static AssignmentTarget toTarget(ResultSet row) throws SQLException {
        String personId = row.getString("person_id");
        return personId != null ? new ToPerson(personId) : new ToGroup(row.getString("group_name"));
    }

    private static DatePeriod toPeriod(ResultSet row) throws SQLException {
        return new DatePeriod(LocalDate.parse(row.getString("from_date")),
                Optional.ofNullable(row.getString("to_date")).map(LocalDate::parse));
    }

    private static String endOf(DatePeriod period) {
        return period.to().map(LocalDate::toString).orElse(null);
    }
}
