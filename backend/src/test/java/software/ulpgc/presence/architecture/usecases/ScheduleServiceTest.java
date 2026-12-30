package software.ulpgc.presence.architecture.usecases;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.presence.architecture.domain.calendar.Assignment;
import software.ulpgc.presence.architecture.domain.calendar.AssignmentTarget.ToGroup;
import software.ulpgc.presence.architecture.domain.calendar.AssignmentTarget.ToPerson;
import software.ulpgc.presence.architecture.domain.calendar.DatePeriod;
import software.ulpgc.presence.architecture.domain.calendar.Holiday;
import software.ulpgc.presence.architecture.domain.calendar.Person;
import software.ulpgc.presence.architecture.domain.schedule.ContinuousSchedule;
import software.ulpgc.presence.architecture.domain.schedule.Schedule;
import software.ulpgc.presence.architecture.domain.schedule.ScheduleInfo;
import software.ulpgc.presence.architecture.domain.schedule.TimeSlot;
import software.ulpgc.presence.infrastructure.adapters.out.sqlite.SqliteCalendarRepository;
import software.ulpgc.presence.infrastructure.adapters.out.sqlite.SqliteDatabase;
import software.ulpgc.presence.infrastructure.adapters.out.sqlite.SqlitePersonRepository;
import software.ulpgc.presence.infrastructure.adapters.out.sqlite.SqliteScheduleRepository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class ScheduleServiceTest {
    private static final LocalDate MONDAY = LocalDate.of(2027, 1, 11);
    private static final Person PERSON = new Person("P001", "Example Person", "office");
    private static final Schedule OFFICE = new ContinuousSchedule(new ScheduleInfo("office", "Office", 10, false),
            Set.of(DayOfWeek.MONDAY), TimeSlot.of("08:00", "15:00"));

    private final SqliteDatabase database = new SqliteDatabase(":memory:");
    private final SqlitePersonRepository people = new SqlitePersonRepository(database);
    private final SqliteScheduleRepository schedules = new SqliteScheduleRepository(database);
    private final ScheduleService service =
            new ScheduleService(schedules, new SqliteCalendarRepository(database, schedules), people);

    @BeforeEach
    void addPersonAndSchedule() {
        new PeopleService(people).add(PERSON);
        service.add(OFFICE);
    }

    @AfterEach
    void close() {
        database.close();
    }

    @Test
    void rejects_repeated_ids() {
        assertConflict(() -> new PeopleService(people).add(PERSON));
        assertConflict(() -> service.add(OFFICE));
    }

    @Test
    void assigns_a_schedule_once_per_period() {
        Assignment first = service.assign("office", new ToPerson("P001"), DatePeriod.between(MONDAY, MONDAY));

        assertConflict(() -> service.assign("office", new ToPerson("P001"), DatePeriod.since(MONDAY)));
        Assignment group = service.assign("office", new ToGroup("office"), DatePeriod.since(MONDAY));
        assertThat(service.assignments()).containsExactly(first, group);
    }

    @Test
    void only_assigns_existing_schedules_to_existing_people() {
        assertThatExceptionOfType(NotFoundException.class)
                .isThrownBy(() -> service.assign("unknown", new ToPerson("P001"), DatePeriod.since(MONDAY)));
        assertThatExceptionOfType(NotFoundException.class)
                .isThrownBy(() -> service.assign("office", new ToPerson("P999"), DatePeriod.since(MONDAY)));
    }

    @Test
    void rejects_repeated_holidays_and_overlapping_exceptions() {
        service.addHoliday(new Holiday(MONDAY, "Example"));
        service.addException("P001", DatePeriod.since(MONDAY), "Leave", List.of());

        assertConflict(() -> service.addHoliday(new Holiday(MONDAY, "Other")));
        assertConflict(() -> service.addException("P001", DatePeriod.since(MONDAY.plusDays(1)), "Leave", List.of()));
        assertThat(service.holidays()).containsExactly(new Holiday(MONDAY, "Example"));
        assertThat(service.exceptions()).hasSize(1);
    }

    private static void assertConflict(Runnable action) {
        assertThatExceptionOfType(ConflictException.class).isThrownBy(action::run);
    }
}
