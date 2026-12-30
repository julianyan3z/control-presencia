package software.ulpgc.presence.infrastructure.adapters.out.sqlite;

import software.ulpgc.presence.architecture.domain.schedule.Schedule;
import software.ulpgc.presence.architecture.ports.out.ScheduleRepository;

import java.util.List;
import java.util.Optional;

/** Stores the common data of every schedule in one table and the details of each type in their own. */
public final class SqliteScheduleRepository implements ScheduleRepository {
    private final SqliteDatabase database;
    private final ScheduleReader reader;
    private final ScheduleWriter writer;

    public SqliteScheduleRepository(SqliteDatabase database) {
        this.database = database;
        this.reader = new ScheduleReader(database);
        this.writer = new ScheduleWriter(database);
    }

    @Override
    public void add(Schedule schedule) {
        database.transaction(() -> writer.insert(schedule));
    }

    @Override
    public Optional<Schedule> findById(String id) {
        return database.query("SELECT * FROM schedules WHERE id = ?", reader::read, id).stream().findFirst();
    }

    @Override
    public List<Schedule> findAll() {
        return database.query("SELECT * FROM schedules ORDER BY id", reader::read);
    }
}
