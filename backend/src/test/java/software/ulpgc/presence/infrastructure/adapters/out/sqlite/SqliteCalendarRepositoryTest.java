package software.ulpgc.presence.infrastructure.adapters.out.sqlite;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.presence.architecture.domain.calendar.Assignment;
import software.ulpgc.presence.architecture.domain.calendar.AssignmentTarget.ToGroup;
import software.ulpgc.presence.architecture.domain.calendar.AssignmentTarget.ToPerson;
import software.ulpgc.presence.architecture.domain.calendar.DatePeriod;
import software.ulpgc.presence.architecture.domain.calendar.Holiday;
import software.ulpgc.presence.architecture.domain.calendar.Person;
import software.ulpgc.presence.architecture.domain.calendar.ScheduleException;
import software.ulpgc.presence.architecture.domain.calendar.WorkCalendar;
import software.ulpgc.presence.architecture.domain.schedule.ContinuousSchedule;
import software.ulpgc.presence.architecture.domain.schedule.Schedule;
import software.ulpgc.presence.architecture.domain.schedule.ScheduleInfo;
import software.ulpgc.presence.architecture.domain.schedule.TimeSlot;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class SqliteCalendarRepositoryTest {
    private static final LocalDate MONDAY = LocalDate.of(2027, 1, 11);
    private static final Schedule OFFICE = new ContinuousSchedule(new ScheduleInfo("office", "Office", 10, false),
            Set.of(DayOfWeek.MONDAY), TimeSlot.of("08:00", "15:00"));
    private final SqliteDatabase database = new SqliteDatabase(":memory:");
    private final SqliteScheduleRepository schedules = new SqliteScheduleRepository(database);
    private final SqliteCalendarRepository calendar = new SqliteCalendarRepository(database, schedules);

    @BeforeEach
    void addPersonAndSchedule() {
        new SqlitePersonRepository(database).add(new Person("P001", "Example Person", "office"));
        schedules.add(OFFICE);
    }

    @AfterEach
    void close() {
        database.close();
    }

    @Test
    void recovers_the_whole_calendar() {
        Assignment toGroup = new Assignment("A1", OFFICE, new ToGroup("office"), DatePeriod.since(MONDAY));
        Assignment toPerson = new Assignment("A2", OFFICE, new ToPerson("P001"),
                DatePeriod.between(MONDAY, MONDAY.plusDays(7)));
        ScheduleException leave = new ScheduleException("E1", "P001",
                DatePeriod.between(MONDAY, MONDAY), "Leave", List.of());
        ScheduleException training = new ScheduleException("E2", "P001", DatePeriod.since(MONDAY.plusDays(1)),
                "Training", List.of(TimeSlot.of("09:00", "11:00"), TimeSlot.of("12:00", "13:00")));

        calendar.addAssignment(toGroup);
        calendar.addAssignment(toPerson);
        calendar.addHoliday(new Holiday(MONDAY, "Example holiday"));
        calendar.addException(leave);
        calendar.addException(training);

        assertThat(calendar.current()).isEqualTo(new WorkCalendar(
                List.of(toGroup, toPerson), Set.of(MONDAY), List.of(leave, training)));
    }

    @Test
    void rejects_assignments_to_unknown_people() {
        Assignment assignment = new Assignment("A1", OFFICE, new ToPerson("P999"), DatePeriod.since(MONDAY));

        assertThatExceptionOfType(DatabaseException.class).isThrownBy(() -> calendar.addAssignment(assignment));
        assertThat(calendar.current().assignments()).isEmpty();
    }
}
