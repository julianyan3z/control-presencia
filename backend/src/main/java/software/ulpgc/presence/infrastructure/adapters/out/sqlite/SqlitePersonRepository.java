package software.ulpgc.presence.infrastructure.adapters.out.sqlite;

import software.ulpgc.presence.architecture.domain.calendar.Person;
import software.ulpgc.presence.architecture.ports.out.PersonRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class SqlitePersonRepository implements PersonRepository {
    private final Connection connection;

    public SqlitePersonRepository(SqliteDatabase database) {
        this.connection = database.connection();
    }

    @Override
    public void add(Person person) {
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO people (id, name, group_name) VALUES (?, ?, ?)")) {
            insert.setString(1, person.id());
            insert.setString(2, person.name());
            insert.setString(3, person.group());
            insert.executeUpdate();
        } catch (SQLException exception) {
            throw new DatabaseException(exception);
        }
    }

    @Override
    public Optional<Person> findById(String id) {
        try (PreparedStatement query = connection.prepareStatement("SELECT * FROM people WHERE id = ?")) {
            query.setString(1, id);
            return read(query).stream().findFirst();
        } catch (SQLException exception) {
            throw new DatabaseException(exception);
        }
    }

    @Override
    public List<Person> findAll() {
        try (PreparedStatement query = connection.prepareStatement("SELECT * FROM people ORDER BY id")) {
            return read(query);
        } catch (SQLException exception) {
            throw new DatabaseException(exception);
        }
    }

    private static List<Person> read(PreparedStatement query) throws SQLException {
        try (ResultSet rows = query.executeQuery()) {
            List<Person> people = new ArrayList<>();
            while (rows.next()) {
                people.add(new Person(rows.getString("id"), rows.getString("name"), rows.getString("group_name")));
            }
            return people;
        }
    }
}
