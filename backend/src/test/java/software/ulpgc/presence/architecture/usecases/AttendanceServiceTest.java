package software.ulpgc.presence.architecture.usecases;

import org.junit.jupiter.api.Test;
import software.ulpgc.presence.architecture.domain.attendance.ClockEvent;
import software.ulpgc.presence.architecture.domain.attendance.ClockEvent.Origin;
import software.ulpgc.presence.architecture.domain.attendance.ClockEvent.Type;
import software.ulpgc.presence.architecture.domain.attendance.ClockEventRejectedException;
import software.ulpgc.presence.architecture.domain.calendar.Assignment;
import software.ulpgc.presence.architecture.domain.calendar.AssignmentTarget;
import software.ulpgc.presence.architecture.domain.calendar.DatePeriod;
import software.ulpgc.presence.architecture.domain.calendar.Person;
import software.ulpgc.presence.architecture.domain.calendar.WorkCalendar;
import software.ulpgc.presence.architecture.domain.schedule.ContinuousSchedule;
import software.ulpgc.presence.architecture.domain.schedule.ScheduleInfo;
import software.ulpgc.presence.architecture.domain.schedule.TimeSlot;
import software.ulpgc.presence.architecture.ports.out.ClockEventRepository;
import software.ulpgc.presence.architecture.ports.out.PersonRepository;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class AttendanceServiceTest {
    private static final LocalDate MONDAY = LocalDate.of(2027, 1, 11);
    private final InMemoryClockEvents events = new InMemoryClockEvents();

    @Test
    void registers_the_event_with_the_server_time() {
        ClockEvent event = serviceAt(MONDAY.atTime(8, 0)).register("P001", Type.IN, Origin.WEB);

        assertThat(event.at()).isEqualTo(MONDAY.atTime(8, 0));
        assertThat(events.findByPerson("P001")).containsExactly(event);
        assertThat(serviceAt(MONDAY.atTime(9, 0)).isPresent("P001")).isTrue();
    }

    @Test
    void does_not_store_rejected_events() {
        assertThatExceptionOfType(ClockEventRejectedException.class)
                .isThrownBy(() -> serviceAt(MONDAY.atTime(8, 0)).register("P001", Type.OUT, Origin.WEB));

        assertThat(events.findByPerson("P001")).isEmpty();
    }

    @Test
    void rejects_unknown_people() {
        AttendanceService service = serviceAt(MONDAY.atTime(8, 0));

        assertThatExceptionOfType(NotFoundException.class)
                .isThrownBy(() -> service.register("P999", Type.IN, Origin.WEB));
        assertThatExceptionOfType(NotFoundException.class).isThrownBy(() -> service.isPresent("P999"));
    }

    @Test
    void needs_a_schedule_to_clock_in_but_not_to_clock_out() {
        serviceAt(MONDAY.atTime(23, 0)).register("P001", Type.IN, Origin.WEB);
        serviceAt(MONDAY.plusDays(1).atTime(7, 0)).register("P001", Type.OUT, Origin.WEB);

        assertThatExceptionOfType(DateOutOfPeriodException.class)
                .isThrownBy(() -> serviceAt(MONDAY.plusDays(1).atTime(8, 0)).register("P001", Type.IN, Origin.WEB));
    }

    @Test
    void cannot_clock_in_without_any_schedule() {
        AttendanceService service = new AttendanceService(new OnePerson(), events,
                () -> new WorkCalendar(List.of(), Set.of(), List.of()), Clock.systemUTC());

        assertThatExceptionOfType(NoAssignedScheduleException.class)
                .isThrownBy(() -> service.register("P001", Type.IN, Origin.WEB));
    }

    private AttendanceService serviceAt(LocalDateTime now) {
        return new AttendanceService(new OnePerson(), events, AttendanceServiceTest::calendarForMondayOnly,
                Clock.fixed(now.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    }

    private static WorkCalendar calendarForMondayOnly() {
        ContinuousSchedule schedule = new ContinuousSchedule(new ScheduleInfo("S1", "Office", 10, false),
                Set.of(DayOfWeek.MONDAY), TimeSlot.of("08:00", "15:00"));
        Assignment assignment = new Assignment("A1", schedule, new AssignmentTarget.ToPerson("P001"),
                DatePeriod.between(MONDAY, MONDAY));
        return new WorkCalendar(List.of(assignment), Set.of(), List.of());
    }

    private static final class OnePerson implements PersonRepository {
        private final Person person = new Person("P001", "Example Person", "office");

        @Override
        public void add(Person person) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<Person> findById(String id) {
            return Optional.of(person).filter(candidate -> candidate.id().equals(id));
        }

        @Override
        public List<Person> findAll() {
            return List.of(person);
        }
    }

    private static final class InMemoryClockEvents implements ClockEventRepository {
        private final List<ClockEvent> events = new ArrayList<>();

        @Override
        public void add(ClockEvent event) {
            events.add(event);
        }

        @Override
        public List<ClockEvent> findByPerson(String personId) {
            return events.stream().filter(event -> event.personId().equals(personId)).toList();
        }
    }
}
