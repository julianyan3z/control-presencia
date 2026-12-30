package software.ulpgc.presence;

import java.time.ZoneId;
import java.util.Map;

/** Settings read from environment variables, with defaults that work on any computer. */
record Configuration(int port, String databaseFile, ZoneId zone, boolean exampleData, String webOrigin) {
    static Configuration from(Map<String, String> environment) {
        return new Configuration(
                Integer.parseInt(environment.getOrDefault("PRESENCE_PORT", "8080")),
                environment.getOrDefault("PRESENCE_DB", "presence.db"),
                ZoneId.of(environment.getOrDefault("PRESENCE_ZONE", "Atlantic/Canary")),
                Boolean.parseBoolean(environment.getOrDefault("PRESENCE_EXAMPLE_DATA", "true")),
                environment.getOrDefault("PRESENCE_WEB_ORIGIN", "http://localhost:8081"));
    }
}
