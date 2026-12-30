package software.ulpgc.presence.infrastructure.adapters.out.sqlite;

import java.util.List;

/** The tables of the database, created the first time it is opened. */
final class Schema {
    static final List<String> STATEMENTS = List.of(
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

    private Schema() {}
}
