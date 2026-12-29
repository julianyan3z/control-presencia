package software.ulpgc.presence.architecture.domain.calendar;

import org.junit.jupiter.api.Test;
import software.ulpgc.presence.architecture.domain.schedule.ContinuousSchedule;
import software.ulpgc.presence.architecture.domain.schedule.Schedule;
import software.ulpgc.presence.architecture.domain.schedule.ScheduleInfo;
import software.ulpgc.presence.architecture.domain.schedule.TimeSlot;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class WorkCalendarTest {
    private static final LocalDate MONDAY = LocalDate.of(2027, 1, 11);
    private static final Person PERSON = new Person("P001", "Example Person", "office");
    private static final Schedule MORNING = schedule("morning", "08:00", "15:00", false);
    private static final Schedule EVENING = schedule("evening", "15:00", "22:00", true);
    private static final Assignment GROUP_MORNING = new Assignment("A1", MORNING,
            new AssignmentTarget.ToGroup("office"), DatePeriod.since(MONDAY));
    private static final Assignment PERSONAL_EVENING = new Assignment("A2", EVENING,
            new AssignmentTarget.ToPerson("P001"), DatePeriod.between(MONDAY, MONDAY.plusDays(1)));

    @Test
    void personal_assignment_overrides_the_group_one_only_during_its_period() {
        for (List<Assignment> assignments : List.of(
                List.of(GROUP_MORNING, PERSONAL_EVENING), List.of(PERSONAL_EVENING, GROUP_MORNING))) {
            WorkCalendar calendar = new WorkCalendar(assignments, Set.of(), List.of());

            assertThat(calendar.scheduleFor(PERSON, MONDAY.plusDays(1))).contains(EVENING);
            assertThat(calendar.scheduleFor(PERSON, MONDAY.plusDays(2))).contains(MORNING);
        }
    }

    @Test
    void nothing_is_planned_without_an_assignment_for_the_date() {
        WorkCalendar calendar = new WorkCalendar(List.of(GROUP_MORNING), Set.of(), List.of());

        assertThat(calendar.scheduleFor(PERSON, MONDAY.minusDays(1))).isEmpty();
        assertThat(calendar.plannedFor(new Person("P002", "Other Person", "shop"), MONDAY)).isEmpty();
    }

    @Test
    void holidays_only_free_schedules_that_do_not_work_on_them() {
        Set<LocalDate> holidays = Set.of(MONDAY);

        assertThat(new WorkCalendar(List.of(GROUP_MORNING), holidays, List.of()).plannedFor(PERSON, MONDAY)).isEmpty();
        assertThat(new WorkCalendar(List.of(PERSONAL_EVENING), holidays, List.of()).plannedFor(PERSON, MONDAY)).hasSize(1);
    }

    @Test
    void exception_replaces_the_schedule_even_on_holidays() {
        TimeSlot special = TimeSlot.of("10:00", "12:00");
        ScheduleException training = new ScheduleException("E1", "P001",
                DatePeriod.between(MONDAY, MONDAY), "Training", List.of(special));
        ScheduleException leave = new ScheduleException("E2", "P001",
                DatePeriod.between(MONDAY.plusDays(1), MONDAY.plusDays(1)), "Leave", List.of());
        WorkCalendar calendar = new WorkCalendar(List.of(GROUP_MORNING), Set.of(MONDAY), List.of(training, leave));

        assertThat(calendar.plannedFor(PERSON, MONDAY)).containsExactly(special.on(MONDAY));
        assertThat(calendar.plannedFor(PERSON, MONDAY.plusDays(1))).isEmpty();
        assertThat(calendar.plannedFor(PERSON, MONDAY.plusDays(2))).hasSize(1);
    }

    @Test
    void assignments_conflict_when_target_and_period_match() {
        Assignment later = new Assignment("A3", MORNING, new AssignmentTarget.ToPerson("P001"),
                DatePeriod.since(MONDAY.plusDays(2)));
        Assignment overlapping = new Assignment("A4", MORNING, new AssignmentTarget.ToPerson("P001"),
                DatePeriod.since(MONDAY.plusDays(1)));

        assertThat(PERSONAL_EVENING.conflictsWith(later)).isFalse();
        assertThat(PERSONAL_EVENING.conflictsWith(overlapping)).isTrue();
        assertThat(PERSONAL_EVENING.conflictsWith(GROUP_MORNING)).isFalse();
    }

    @Test
    void period_cannot_end_before_it_starts() {
        assertThatIllegalArgumentException().isThrownBy(() -> DatePeriod.between(MONDAY, MONDAY.minusDays(1)));
    }

    private static Schedule schedule(String id, String start, String end, boolean worksOnHolidays) {
        return new ContinuousSchedule(new ScheduleInfo(id, id, 10, worksOnHolidays),
                EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), TimeSlot.of(start, end));
    }
}
