package software.ulpgc.presence.architecture.domain.schedule;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ScheduleTest {
    private static final LocalDate MONDAY = LocalDate.of(2027, 1, 11);
    private static final Set<DayOfWeek> WEEKDAYS = EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY);
    private static final ScheduleInfo INFO = new ScheduleInfo("schedule", "Example", 10, false);
    private static final TimeSlot MORNING = TimeSlot.of("07:00", "15:00");
    private static final TimeSlot NIGHT = TimeSlot.of("23:00", "07:00");

    @Test
    void continuous_schedule_plans_one_interval_on_working_days_only() {
        Schedule office = new ContinuousSchedule(INFO, WEEKDAYS, TimeSlot.of("08:00", "15:00"));

        assertThat(office.plannedOn(MONDAY)).containsExactly(
                PlannedInterval.required(MONDAY, MONDAY.atTime(8, 0), MONDAY.atTime(15, 0)));
        assertThat(office.plannedOn(MONDAY.plusDays(5))).isEmpty();
    }

    @Test
    void split_schedule_plans_every_slot() {
        Schedule restaurant = new SplitSchedule(INFO, WEEKDAYS,
                List.of(TimeSlot.of("12:00", "16:00"), TimeSlot.of("20:00", "00:00")));

        assertThat(restaurant.plannedOn(MONDAY)).containsExactly(
                PlannedInterval.required(MONDAY, MONDAY.atTime(12, 0), MONDAY.atTime(16, 0)),
                PlannedInterval.required(MONDAY, MONDAY.atTime(20, 0), MONDAY.plusDays(1).atStartOfDay()));
    }

    @Test
    void split_schedule_rejects_missing_or_overlapping_slots() {
        assertThatIllegalArgumentException().isThrownBy(() -> new SplitSchedule(INFO, WEEKDAYS, List.of(MORNING)));
        assertThatIllegalArgumentException().isThrownBy(() -> new SplitSchedule(INFO, WEEKDAYS,
                List.of(TimeSlot.of("09:00", "14:00"), TimeSlot.of("13:00", "18:00"))));
        assertThatIllegalArgumentException().isThrownBy(() -> new SplitSchedule(INFO, WEEKDAYS,
                List.of(TimeSlot.of("06:00", "10:00"), TimeSlot.of("22:00", "07:00"))));
    }

    @Test
    void rotation_repeats_its_cycle_and_respects_days_off() {
        RotatingShiftSchedule ward = new RotatingShiftSchedule(INFO, MONDAY,
                List.of(Shift.work("Morning", MORNING), Shift.work("Night", NIGHT), Shift.dayOff()));

        assertThat(ward.shiftOn(MONDAY).name()).isEqualTo("Morning");
        assertThat(ward.shiftOn(MONDAY.plusDays(4)).name()).isEqualTo("Night");
        assertThat(ward.plannedOn(MONDAY.plusDays(2))).isEmpty();
        assertThat(ward.plannedOn(MONDAY.minusDays(3))).isEmpty();
    }

    @Test
    void night_shift_belongs_to_the_day_it_starts() {
        PlannedInterval night = NIGHT.on(MONDAY);

        assertThat(night.workday()).isEqualTo(MONDAY);
        assertThat(night.end()).isEqualTo(MONDAY.plusDays(1).atTime(7, 0));
        assertThat(night.duration()).isEqualTo(Duration.ofHours(8));
    }

    @Test
    void on_call_schedule_distinguishes_on_site_from_remote_duties() {
        Schedule onCall = new OnCallSchedule(INFO, List.of(
                duty(MONDAY.plusDays(3), OnCallMode.REMOTE), duty(MONDAY, OnCallMode.ON_SITE)));

        PlannedInterval onSite = onCall.plannedOn(MONDAY).getFirst();
        assertThat(onSite.attendanceRequired()).isTrue();
        assertThat(onSite.duration()).isEqualTo(Duration.ofHours(24));
        assertThat(onCall.plannedOn(MONDAY.plusDays(1))).isEmpty();
        assertThat(onCall.plannedOn(MONDAY.plusDays(3)).getFirst().attendanceRequired()).isFalse();
    }

    @Test
    void on_call_duties_cannot_overlap_or_exceed_a_day() {
        LocalDateTime start = MONDAY.atTime(8, 0);
        assertThatIllegalArgumentException().isThrownBy(() -> new OnCallSchedule(INFO, List.of(
                duty(MONDAY, OnCallMode.ON_SITE),
                new OnCallDuty(start.plusHours(10), Duration.ofHours(4), OnCallMode.REMOTE))));
        assertThatIllegalArgumentException().isThrownBy(
                () -> new OnCallDuty(start, Duration.ofHours(25), OnCallMode.ON_SITE));
    }

    private static OnCallDuty duty(LocalDate date, OnCallMode mode) {
        return new OnCallDuty(date.atTime(8, 0), Duration.ofHours(24), mode);
    }
}
