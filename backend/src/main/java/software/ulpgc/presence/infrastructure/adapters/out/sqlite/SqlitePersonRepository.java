package software.ulpgc.presence.infrastructure.adapters.out.sqlite;

import software.ulpgc.presence.architecture.domain.calendar.Person;
import software.ulpgc.presence.architecture.ports.out.PersonRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public final class SqlitePersonRepository implements PersonRepository {
    private final SqliteDatabase database;

    public SqlitePersonRepository(SqliteDatabase database) {
        this.database = database;
    }

    @Override
    public void add(Person person) {
        database.execute("INSERT INTO people (id, name, group_name) VALUES (?, ?, ?)",
                person.id(), person.name(), person.group());
    }

    @Override
    public Optional<Person> findById(String id) {
        return database.query("SELECT * FROM people WHERE id = ?", SqlitePersonRepository::toPerson, id)
                .stream().findFirst();
    }

    @Override
    public List<Person> findAll() {
        return database.query("SELECT * FROM people ORDER BY id", SqlitePersonRepository::toPerson);
    }

    private static Person toPerson(ResultSet row) throws SQLException {
        return new Person(row.getString("id"), row.getString("name"), row.getString("group_name"));
    }
}
