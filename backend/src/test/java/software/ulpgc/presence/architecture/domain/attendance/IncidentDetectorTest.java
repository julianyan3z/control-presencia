package software.ulpgc.presence.architecture.domain.attendance;

import org.junit.jupiter.api.Test;
import software.ulpgc.presence.architecture.domain.attendance.Incident.Type;
import software.ulpgc.presence.architecture.domain.schedule.PlannedInterval;
import software.ulpgc.presence.architecture.domain.schedule.TimeSlot;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class IncidentDetectorTest {
    private static final LocalDate DAY = LocalDate.of(2027, 1, 11);
    private static final LocalDateTime NEXT_DAY = DAY.plusDays(1).atTime(12, 0);
    private static final PlannedInterval OFFICE = TimeSlot.of("08:00", "15:00").on(DAY);
    private static final PlannedInterval LUNCH = TimeSlot.of("12:00", "16:00").on(DAY);
    private static final PlannedInterval DINNER = TimeSlot.of("20:00", "00:00").on(DAY);
    private static final PlannedInterval NIGHT = TimeSlot.of("23:00", "07:00").on(DAY);
    private final IncidentDetector detector = new IncidentDetector(10);

    @Test
    void accepts_small_deviations_within_the_tolerance() {
        assertThat(detect(OFFICE, NEXT_DAY, session(at(8, 10), at(14, 50)))).isEmpty();
    }

    @Test
    void detects_late_arrival_and_early_departure() {
        assertThat(detect(OFFICE, NEXT_DAY, session(at(8, 25), at(14, 0)))).containsExactly(
                new Incident(Type.LATE_ARRIVAL, OFFICE, Duration.ofMinutes(25)),
                new Incident(Type.EARLY_DEPARTURE, OFFICE, Duration.ofHours(1)));
    }

    @Test
    void a_person_who_has_not_arrived_is_late_first_and_absent_at_the_end() {
        assertThat(detect(OFFICE, at(8, 5))).isEmpty();
        assertThat(detect(OFFICE, at(9, 0))).containsExactly(
                new Incident(Type.LATE_ARRIVAL, OFFICE, Duration.ofHours(1)));
        assertThat(detect(OFFICE, at(15, 0))).containsExactly(
                new Incident(Type.ABSENCE, OFFICE, Duration.ofHours(7)));
    }

    @Test
    void evaluates_each_slot_of_a_split_day() {
        List<Incident> incidents = detector.detect(List.of(LUNCH, DINNER),
                List.of(session(at(12, 0), at(16, 0))), NEXT_DAY);

        assertThat(incidents).containsExactly(new Incident(Type.ABSENCE, DINNER, Duration.ofHours(4)));
    }

    @Test
    void evaluates_a_night_shift_across_midnight() {
        WorkSession session = session(at(23, 0), DAY.plusDays(1).atTime(6, 0));

        assertThat(detect(NIGHT, NEXT_DAY, session)).containsExactly(
                new Incident(Type.EARLY_DEPARTURE, NIGHT, Duration.ofHours(1)));
    }

    @Test
    void reports_a_missing_clock_out_after_a_margin() {
        WorkSession open = openSession(at(8, 0));

        assertThat(detect(OFFICE, at(16, 0), open)).isEmpty();
        assertThat(detect(OFFICE, at(18, 0), open)).containsExactly(
                new Incident(Type.MISSING_CLOCK_OUT, OFFICE, Duration.ZERO));
    }

    @Test
    void a_forgotten_session_does_not_hide_the_absence_of_the_next_day() {
        assertThat(detect(OFFICE, NEXT_DAY, openSession(at(8, 0).minusDays(1))))
                .extracting(Incident::type).containsExactly(Type.ABSENCE);
    }

    @Test
    void remote_on_call_duties_do_not_require_attendance() {
        PlannedInterval remote = PlannedInterval.onCall(DAY, at(8, 0), at(20, 0));

        assertThat(detect(remote, NEXT_DAY)).isEmpty();
    }

    private List<Incident> detect(PlannedInterval interval, LocalDateTime now, WorkSession... sessions) {
        return detector.detect(List.of(interval), List.of(sessions), now);
    }

    private static LocalDateTime at(int hour, int minute) {
        return DAY.atTime(hour, minute);
    }

    private static WorkSession session(LocalDateTime start, LocalDateTime end) {
        return new WorkSession(start, Optional.of(end));
    }

    private static WorkSession openSession(LocalDateTime start) {
        return new WorkSession(start, Optional.empty());
    }
}
