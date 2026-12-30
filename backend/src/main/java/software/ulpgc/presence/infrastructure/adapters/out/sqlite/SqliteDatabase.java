package software.ulpgc.presence.infrastructure.adapters.out.sqlite;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Runs SQL against the database file. Its methods are synchronized because they share one connection. */
public final class SqliteDatabase implements AutoCloseable {
    private final Connection connection;

    public SqliteDatabase(String file) {
        try {
            connection = DriverManager.getConnection("jdbc:sqlite:" + file);
        } catch (SQLException exception) {
            throw new DatabaseException(exception);
        }
        execute("PRAGMA foreign_keys = ON");
        Schema.STATEMENTS.forEach(this::execute);
    }

    synchronized void execute(String sql, Object... parameters) {
        try (PreparedStatement statement = prepare(sql, parameters)) {
            statement.execute();
        } catch (SQLException exception) {
            throw new DatabaseException(exception);
        }
    }

    synchronized <T> List<T> query(String sql, RowMapper<T> mapper, Object... parameters) {
        try (PreparedStatement statement = prepare(sql, parameters); ResultSet rows = statement.executeQuery()) {
            List<T> results = new ArrayList<>();
            while (rows.next()) results.add(mapper.map(rows));
            return results;
        } catch (SQLException exception) {
            throw new DatabaseException(exception);
        }
    }

    /** Applies all the changes made by the action, or none of them if it fails. */
    synchronized void transaction(Runnable action) {
        execute("BEGIN");
        try {
            action.run();
            execute("COMMIT");
        } catch (RuntimeException exception) {
            execute("ROLLBACK");
            throw exception;
        }
    }

    @Override
    public synchronized void close() {
        try {
            connection.close();
        } catch (SQLException exception) {
            throw new DatabaseException(exception);
        }
    }

    private PreparedStatement prepare(String sql, Object... parameters) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        for (int i = 0; i < parameters.length; i++) statement.setObject(i + 1, parameters[i]);
        return statement;
    }

    interface RowMapper<T> {
        T map(ResultSet row) throws SQLException;
    }
}
