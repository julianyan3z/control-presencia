package software.ulpgc.presence.architecture.domain.attendance;

import org.junit.jupiter.api.Test;
import software.ulpgc.presence.architecture.domain.calendar.Assignment;
import software.ulpgc.presence.architecture.domain.calendar.AssignmentTarget.ToPerson;
import software.ulpgc.presence.architecture.domain.calendar.DatePeriod;
import software.ulpgc.presence.architecture.domain.calendar.Person;
import software.ulpgc.presence.architecture.domain.calendar.WorkCalendar;
import software.ulpgc.presence.architecture.domain.schedule.RotatingShiftSchedule;
import software.ulpgc.presence.architecture.domain.schedule.ScheduleInfo;
import software.ulpgc.presence.architecture.domain.schedule.Shift;
import software.ulpgc.presence.architecture.domain.schedule.TimeSlot;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class AttendanceCalculatorTest {
    private static final LocalDate DAY = LocalDate.of(2027, 1, 11);
    private static final LocalDate NIGHT = DAY.plusDays(1);
    private static final LocalDate REST = DAY.plusDays(2);
    private static final LocalDateTime LATER = DAY.plusDays(3).atTime(12, 0);

    @Test
    void a_normal_day_has_no_balance() {
        DailyAttendance day = calculator(LATER, session(DAY.atTime(8, 0), DAY.atTime(15, 0))).on(DAY);

        assertThat(day.status()).isEqualTo(DayStatus.COMPLETED);
        assertThat(day.worked()).isEqualTo(Duration.ofHours(7));
        assertThat(day.balance()).isZero();
    }

    @Test
    void leaving_early_gives_a_negative_balance() {
        DailyAttendance day = calculator(LATER, session(DAY.atTime(8, 0), DAY.atTime(13, 0))).on(DAY);

        assertThat(day.status()).isEqualTo(DayStatus.WITH_INCIDENTS);
        assertThat(day.balance()).isEqualTo(Duration.ofHours(-2));
    }

    @Test
    void a_session_after_midnight_belongs_to_the_night_shift_of_the_previous_day() {
        AttendanceCalculator calculator =
                calculator(LATER, session(REST.atTime(0, 30), REST.atTime(7, 0)));

        assertThat(calculator.on(NIGHT).worked()).isEqualTo(Duration.ofMinutes(390));
        assertThat(calculator.on(NIGHT).status()).isEqualTo(DayStatus.WITH_INCIDENTS);
        assertThat(calculator.on(REST).sessions()).isEmpty();
        assertThat(calculator.on(REST).status()).isEqualTo(DayStatus.DAY_OFF);
    }

    @Test
    void the_status_changes_while_the_day_goes_by() {
        assertThat(calculator(DAY.atTime(7, 0)).on(DAY).status()).isEqualTo(DayStatus.PENDING);
        assertThat(calculator(DAY.atTime(9, 0)).on(DAY).status()).isEqualTo(DayStatus.LATE);
        assertThat(calculator(DAY.atTime(15, 0)).on(DAY).status()).isEqualTo(DayStatus.ABSENT);
    }

    @Test
    void an_open_session_means_present_until_it_is_clearly_forgotten() {
        WorkSession open = new WorkSession(DAY.atTime(8, 0), Optional.empty());

        assertThat(calculator(DAY.atTime(10, 0), open).on(DAY).status()).isEqualTo(DayStatus.PRESENT);
        assertThat(calculator(LATER, open).on(DAY).status()).isEqualTo(DayStatus.MISSING_CLOCK_OUT);
    }

    @Test
    void work_that_has_not_finished_is_not_expected_yet() {
        assertThat(calculator(DAY.atTime(10, 0)).on(DAY).expected()).isZero();
        assertThat(calculator(DAY.atTime(15, 0)).on(DAY).expected()).isEqualTo(Duration.ofHours(7));
    }

    private static AttendanceCalculator calculator(LocalDateTime now, WorkSession... sessions) {
        Person person = new Person("P001", "Example Person", "hospital");
        RotatingShiftSchedule schedule = new RotatingShiftSchedule(new ScheduleInfo("ward", "Ward", 10, true), DAY,
                List.of(Shift.work("Morning", TimeSlot.of("08:00", "15:00")),
                        Shift.work("Night", TimeSlot.of("23:00", "07:00")), Shift.dayOff()));
        Assignment assignment = new Assignment("A1", schedule, new ToPerson("P001"), DatePeriod.since(DAY));
        WorkCalendar calendar = new WorkCalendar(List.of(assignment), Set.of(), List.of());
        return new AttendanceCalculator(person, calendar, List.of(sessions), now);
    }

    private static WorkSession session(LocalDateTime start, LocalDateTime end) {
        return new WorkSession(start, Optional.of(end));
    }
}
