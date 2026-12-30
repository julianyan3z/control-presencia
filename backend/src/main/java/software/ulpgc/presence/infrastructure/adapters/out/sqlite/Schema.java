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
            """,
            """
            CREATE TABLE IF NOT EXISTS schedules (
                id TEXT PRIMARY KEY,
                type TEXT NOT NULL CHECK (type IN ('CONTINUOUS', 'SPLIT', 'ROTATING', 'ON_CALL')),
                name TEXT NOT NULL,
                tolerance_minutes INTEGER NOT NULL,
                works_on_holidays INTEGER NOT NULL,
                cycle_start TEXT
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS schedule_days (
                schedule_id TEXT NOT NULL REFERENCES schedules(id),
                day TEXT NOT NULL,
                PRIMARY KEY (schedule_id, day)
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS schedule_slots (
                schedule_id TEXT NOT NULL REFERENCES schedules(id),
                position INTEGER NOT NULL,
                start_time TEXT NOT NULL,
                end_time TEXT NOT NULL,
                PRIMARY KEY (schedule_id, position)
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS rotation_shifts (
                schedule_id TEXT NOT NULL REFERENCES schedules(id),
                position INTEGER NOT NULL,
                name TEXT NOT NULL,
                start_time TEXT,
                end_time TEXT,
                PRIMARY KEY (schedule_id, position)
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS on_call_duties (
                schedule_id TEXT NOT NULL REFERENCES schedules(id),
                starts_at TEXT NOT NULL,
                duration TEXT NOT NULL,
                mode TEXT NOT NULL,
                PRIMARY KEY (schedule_id, starts_at)
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS assignments (
                id TEXT PRIMARY KEY,
                schedule_id TEXT NOT NULL REFERENCES schedules(id),
                person_id TEXT REFERENCES people(id),
                group_name TEXT,
                from_date TEXT NOT NULL,
                to_date TEXT,
                CHECK ((person_id IS NULL) <> (group_name IS NULL))
            )
            """,
            "CREATE TABLE IF NOT EXISTS holidays (date TEXT PRIMARY KEY, name TEXT NOT NULL)",
            """
            CREATE TABLE IF NOT EXISTS schedule_exceptions (
                id TEXT PRIMARY KEY,
                person_id TEXT NOT NULL REFERENCES people(id),
                from_date TEXT NOT NULL,
                to_date TEXT,
                reason TEXT NOT NULL
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS exception_slots (
                exception_id TEXT NOT NULL REFERENCES schedule_exceptions(id),
                position INTEGER NOT NULL,
                start_time TEXT NOT NULL,
                end_time TEXT NOT NULL,
                PRIMARY KEY (exception_id, position)
            )
            """);

    private Schema() {}
}
