package software.ulpgc.presence.infrastructure.adapters.out.sqlite;

import java.sql.SQLException;

public class DatabaseException extends RuntimeException {
    public DatabaseException(SQLException cause) {
        super("Database error: " + cause.getMessage(), cause);
    }
}
