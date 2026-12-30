package software.ulpgc.presence.infrastructure.adapters.out.sqlite;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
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

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class SqliteScheduleRepositoryTest {
    private static final LocalDate MONDAY = LocalDate.of(2027, 1, 11);
    private final SqliteDatabase database = new SqliteDatabase(":memory:");
    private final SqliteScheduleRepository schedules = new SqliteScheduleRepository(database);

    @AfterEach
    void close() {
        database.close();
    }

    @ParameterizedTest
    @MethodSource("everyType")
    void recovers_the_same_schedule(Schedule schedule) {
        schedules.add(schedule);

        assertThat(schedules.findById(schedule.info().id())).contains(schedule);
    }

    @Test
    void lists_all_schedules() {
        everyType().forEach(schedules::add);

        assertThat(schedules.findAll()).containsExactlyInAnyOrderElementsOf(everyType());
        assertThat(schedules.findById("unknown")).isEmpty();
    }

    @Test
    void rejects_a_repeated_id_without_changing_the_original() {
        Schedule original = everyType().getFirst();
        schedules.add(original);

        assertThatExceptionOfType(DatabaseException.class).isThrownBy(() -> schedules.add(original));
        assertThat(schedules.findAll()).containsExactly(original);
    }

    private static List<Schedule> everyType() {
        Set<DayOfWeek> days = Set.of(DayOfWeek.MONDAY, DayOfWeek.FRIDAY);
        return List.of(
                new ContinuousSchedule(info("office", false), days, TimeSlot.of("08:00", "15:00")),
                new SplitSchedule(info("restaurant", true), days,
                        List.of(TimeSlot.of("12:00", "16:00"), TimeSlot.of("20:00", "00:00"))),
                new RotatingShiftSchedule(info("ward", true), MONDAY,
                        List.of(Shift.work("Morning", TimeSlot.of("07:00", "15:00")),
                                Shift.work("Night", TimeSlot.of("23:00", "07:00")), Shift.dayOff())),
                new OnCallSchedule(info("on-call", true), List.of(
                        new OnCallDuty(MONDAY.atTime(8, 0), Duration.ofHours(24), OnCallMode.ON_SITE),
                        new OnCallDuty(MONDAY.plusDays(4).atTime(20, 0), Duration.ofHours(12), OnCallMode.REMOTE))));
    }

    private static ScheduleInfo info(String id, boolean worksOnHolidays) {
        return new ScheduleInfo(id, "Example " + id, 10, worksOnHolidays);
    }
}
