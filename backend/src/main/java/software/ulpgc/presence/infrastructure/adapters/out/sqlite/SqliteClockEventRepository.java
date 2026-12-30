package software.ulpgc.presence.infrastructure.adapters.out.sqlite;

import software.ulpgc.presence.architecture.domain.attendance.ClockEvent;
import software.ulpgc.presence.architecture.ports.out.ClockEventRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public final class SqliteClockEventRepository implements ClockEventRepository {
    private final SqliteDatabase database;

    public SqliteClockEventRepository(SqliteDatabase database) {
        this.database = database;
    }

    @Override
    public void add(ClockEvent event) {
        database.execute("INSERT INTO clock_events (person_id, type, occurred_at, origin) VALUES (?, ?, ?, ?)",
                event.personId(), event.type().name(), event.at().toString(), event.origin().name());
    }

    @Override
    public List<ClockEvent> findByPerson(String personId) {
        return database.query("SELECT * FROM clock_events WHERE person_id = ? ORDER BY id",
                SqliteClockEventRepository::toClockEvent, personId);
    }

    private static ClockEvent toClockEvent(ResultSet row) throws SQLException {
        return new ClockEvent(row.getString("person_id"),
                ClockEvent.Type.valueOf(row.getString("type")),
                LocalDateTime.parse(row.getString("occurred_at")),
                ClockEvent.Origin.valueOf(row.getString("origin")));
    }
}
