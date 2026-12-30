package software.ulpgc.presence.infrastructure.adapters.out.sqlite;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.presence.architecture.domain.attendance.ClockEvent;
import software.ulpgc.presence.architecture.domain.attendance.ClockEvent.Origin;
import software.ulpgc.presence.architecture.domain.attendance.ClockEvent.Type;
import software.ulpgc.presence.architecture.domain.calendar.Person;

import java.nio.file.Path;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class SqliteRepositoriesTest {
    private static final Person PERSON = new Person("P001", "Example Person", "office");
    private static final LocalDateTime MORNING = LocalDateTime.of(2027, 1, 11, 8, 0);
    private static final ClockEvent IN = new ClockEvent("P001", Type.IN, MORNING, Origin.WEB);
    private static final ClockEvent OUT = new ClockEvent("P001", Type.OUT, MORNING.plusHours(7), Origin.MANUAL);

    @TempDir
    private Path directory;

    @Test
    void data_survives_a_restart() {
        try (SqliteDatabase database = open()) {
            new SqlitePersonRepository(database).add(PERSON);
            new SqliteClockEventRepository(database).add(IN);
            new SqliteClockEventRepository(database).add(OUT);
        }
        try (SqliteDatabase database = open()) {
            SqlitePersonRepository people = new SqlitePersonRepository(database);
            assertThat(people.findById("P001")).contains(PERSON);
            assertThat(people.findById("P999")).isEmpty();
            assertThat(people.findAll()).containsExactly(PERSON);
            assertThat(new SqliteClockEventRepository(database).findByPerson("P001")).containsExactly(IN, OUT);
        }
    }

    @Test
    void clock_events_cannot_be_modified_or_deleted() {
        try (SqliteDatabase database = open()) {
            new SqlitePersonRepository(database).add(PERSON);
            new SqliteClockEventRepository(database).add(IN);

            assertThatExceptionOfType(DatabaseException.class)
                    .isThrownBy(() -> database.execute("UPDATE clock_events SET type = 'OUT'"));
            assertThatExceptionOfType(DatabaseException.class)
                    .isThrownBy(() -> database.execute("DELETE FROM clock_events"));
            assertThat(new SqliteClockEventRepository(database).findByPerson("P001")).containsExactly(IN);
        }
    }

    @Test
    void does_not_store_events_of_unknown_people() {
        try (SqliteDatabase database = open()) {
            assertThatExceptionOfType(DatabaseException.class)
                    .isThrownBy(() -> new SqliteClockEventRepository(database).add(IN));
        }
    }

    @Test
    void a_failed_transaction_leaves_no_changes() {
        try (SqliteDatabase database = open()) {
            SqlitePersonRepository people = new SqlitePersonRepository(database);

            assertThatExceptionOfType(DatabaseException.class).isThrownBy(() -> database.transaction(() -> {
                people.add(PERSON);
                people.add(PERSON);
            }));
            assertThat(people.findAll()).isEmpty();
        }
    }

    private SqliteDatabase open() {
        return new SqliteDatabase(directory.resolve("presence.db").toString());
    }
}
