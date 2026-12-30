package software.ulpgc.presence.infrastructure.adapters.in.http;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;

/** Reads fields of a request, explaining which one is missing or wrong. */
final class Fields {
    private Fields() {}

    static <T> T required(T value, String name) {
        if (value == null) throw new IllegalArgumentException("Field '" + name + "' is required");
        return value;
    }

    static LocalDate date(String value, String name) {
        return LocalDate.parse(required(value, name));
    }

    static LocalDateTime dateTime(String value, String name) {
        return LocalDateTime.parse(required(value, name));
    }

    static <E extends Enum<E>> E option(Class<E> type, String value, String name) {
        E[] options = type.getEnumConstants();
        return Arrays.stream(options)
                .filter(option -> option.name().equals(required(value, name)))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Field '" + name + "' must be one of " + Arrays.toString(options)));
    }
}
