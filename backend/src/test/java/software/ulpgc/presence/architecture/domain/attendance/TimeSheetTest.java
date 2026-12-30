package software.ulpgc.presence.architecture.domain.attendance;

import org.junit.jupiter.api.Test;
import software.ulpgc.presence.architecture.domain.attendance.ClockEvent.Origin;
import software.ulpgc.presence.architecture.domain.attendance.ClockEvent.Type;
import software.ulpgc.presence.architecture.domain.attendance.ClockEventRejectedException.Reason;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class TimeSheetTest {
    private static final LocalDateTime MIDNIGHT = LocalDateTime.of(2027, 1, 11, 0, 0);
    private final TimeSheet timeSheet = new TimeSheet("P001");

    @Test
    void adds_up_the_sessions_of_a_split_day() {
        register(Type.IN, 9);
        register(Type.OUT, 14);
        register(Type.IN, 17);
        register(Type.OUT, 20);

        assertThat(timeSheet.sessions()).hasSize(2);
        assertThat(timeSheet.worked()).isEqualTo(Duration.ofHours(8));
        assertThat(timeSheet.isPresent()).isFalse();
    }

    @Test
    void counts_a_night_session_that_crosses_midnight() {
        register(Type.IN, 23);
        register(Type.OUT, 31);

        assertThat(timeSheet.worked()).isEqualTo(Duration.ofHours(8));
    }

    @Test
    void person_is_present_while_the_session_is_open() {
        register(Type.IN, 9);

        assertThat(timeSheet.isPresent()).isTrue();
        assertThat(timeSheet.sessions().getFirst().isOpen()).isTrue();
        assertThat(timeSheet.worked()).isZero();
    }

    @Test
    void rejects_incoherent_events_without_storing_them() {
        assertRejected(event("P001", Type.OUT, MIDNIGHT), Reason.NOT_CLOCKED_IN);
        register(Type.IN, 9);
        assertRejected(event("P001", Type.IN, MIDNIGHT.plusHours(9).plusSeconds(5)), Reason.DUPLICATED);
        assertRejected(event("P001", Type.IN, MIDNIGHT.plusHours(10)), Reason.ALREADY_CLOCKED_IN);
        assertRejected(event("P001", Type.OUT, MIDNIGHT.plusHours(8)), Reason.OUT_OF_ORDER);

        assertThat(timeSheet.sessions()).hasSize(1);
    }

    @Test
    void allows_a_new_session_after_a_forgotten_clock_out() {
        register(Type.IN, 8);
        register(Type.IN, 32);
        register(Type.OUT, 39);

        assertThat(timeSheet.sessions()).extracting(WorkSession::isOpen).containsExactly(true, false);
        assertThat(timeSheet.worked()).isEqualTo(Duration.ofHours(7));
    }

    @Test
    void does_not_accept_events_from_another_person() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> timeSheet.register(event("P002", Type.IN, MIDNIGHT)));
    }

    private void register(Type type, int hours) {
        timeSheet.register(event("P001", type, MIDNIGHT.plusHours(hours)));
    }

    private void assertRejected(ClockEvent event, Reason reason) {
        assertThatExceptionOfType(ClockEventRejectedException.class)
                .isThrownBy(() -> timeSheet.register(event))
                .satisfies(exception -> assertThat(exception.reason()).isEqualTo(reason));
    }

    private static ClockEvent event(String personId, Type type, LocalDateTime at) {
        return new ClockEvent(personId, type, at, Origin.WEB);
    }
}
