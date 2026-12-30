package software.ulpgc.presence.infrastructure.adapters.out.sqlite;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

/** Opens the database file and creates the tables the first time. */
public final class SqliteDatabase implements AutoCloseable {
    private static final List<String> SCHEMA = List.of(
            """
            CREATE TABLE IF NOT EXISTS people (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                group_name TEXT NOT NULL
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS clock_events (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                person_id TEXT NOT NULL REFERENCES people(id),
                type TEXT NOT NULL,
                occurred_at TEXT NOT NULL,
                origin TEXT NOT NULL
            )
            """,
            "CREATE INDEX IF NOT EXISTS clock_events_by_person ON clock_events(person_id, id)",
            """
            CREATE TRIGGER IF NOT EXISTS clock_events_cannot_change BEFORE UPDATE ON clock_events
            BEGIN SELECT RAISE(ABORT, 'Clock events cannot be modified'); END
            """,
            """
            CREATE TRIGGER IF NOT EXISTS clock_events_cannot_be_deleted BEFORE DELETE ON clock_events
            BEGIN SELECT RAISE(ABORT, 'Clock events cannot be deleted'); END
            """);

    private final Connection connection;

    public SqliteDatabase(String file) {
        try {
            connection = DriverManager.getConnection("jdbc:sqlite:" + file);
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
                for (String sql : SCHEMA) statement.execute(sql);
            }
        } catch (SQLException exception) {
            throw new DatabaseException(exception);
        }
    }

    Connection connection() {
        return connection;
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException exception) {
            throw new DatabaseException(exception);
        }
    }
}
