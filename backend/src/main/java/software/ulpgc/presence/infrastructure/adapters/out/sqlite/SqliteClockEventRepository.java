package software.ulpgc.presence.infrastructure.adapters.out.sqlite;

import software.ulpgc.presence.architecture.domain.attendance.ClockEvent;
import software.ulpgc.presence.architecture.ports.out.ClockEventRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class SqliteClockEventRepository implements ClockEventRepository {
    private final Connection connection;

    public SqliteClockEventRepository(SqliteDatabase database) {
        this.connection = database.connection();
    }

    @Override
    public void add(ClockEvent event) {
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO clock_events (person_id, type, occurred_at, origin) VALUES (?, ?, ?, ?)")) {
            insert.setString(1, event.personId());
            insert.setString(2, event.type().name());
            insert.setString(3, event.at().toString());
            insert.setString(4, event.origin().name());
            insert.executeUpdate();
        } catch (SQLException exception) {
            throw new DatabaseException(exception);
        }
    }

    @Override
    public List<ClockEvent> findByPerson(String personId) {
        try (PreparedStatement query = connection.prepareStatement(
                "SELECT * FROM clock_events WHERE person_id = ? ORDER BY id")) {
            query.setString(1, personId);
            try (ResultSet rows = query.executeQuery()) {
                List<ClockEvent> events = new ArrayList<>();
                while (rows.next()) events.add(toClockEvent(rows));
                return events;
            }
        } catch (SQLException exception) {
            throw new DatabaseException(exception);
        }
    }

    private static ClockEvent toClockEvent(ResultSet row) throws SQLException {
        return new ClockEvent(row.getString("person_id"),
                ClockEvent.Type.valueOf(row.getString("type")),
                LocalDateTime.parse(row.getString("occurred_at")),
                ClockEvent.Origin.valueOf(row.getString("origin")));
    }
}
