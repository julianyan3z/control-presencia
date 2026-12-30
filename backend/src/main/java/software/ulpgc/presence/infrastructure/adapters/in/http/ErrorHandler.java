package software.ulpgc.presence.infrastructure.adapters.in.http;

import com.google.gson.JsonParseException;
import io.javalin.http.HttpResponseException;
import software.ulpgc.presence.architecture.domain.attendance.ClockEventRejectedException;
import software.ulpgc.presence.architecture.usecases.ConflictException;
import software.ulpgc.presence.architecture.usecases.DateOutOfPeriodException;
import software.ulpgc.presence.architecture.usecases.NoAssignedScheduleException;
import software.ulpgc.presence.architecture.usecases.NotFoundException;

import java.time.DateTimeException;

/** Translates the exceptions of the application into HTTP errors. */
final class ErrorHandler {
    private static final System.Logger LOGGER = System.getLogger(ErrorHandler.class.getName());

    record HttpError(int status, ErrorJson body) {}

    private ErrorHandler() {}

    static HttpError toHttp(Exception exception) {
        return switch (exception) {
            case NotFoundException it -> error(404, it.resource() + "_NOT_FOUND", it);
            case ClockEventRejectedException it -> error(409, it.reason().name(), it);
            case NoAssignedScheduleException it -> error(409, "NO_ASSIGNED_SCHEDULE", it);
            case DateOutOfPeriodException it -> error(409, "DATE_OUT_OF_PERIOD", it);
            case ConflictException it -> error(409, "CONFLICT", it);
            case IllegalArgumentException it -> error(400, "INVALID_DATA", it);
            case DateTimeException it -> error(400, "INVALID_DATA", it);
            case JsonParseException it -> new HttpError(400, new ErrorJson("INVALID_JSON", "The body is not valid JSON"));
            case HttpResponseException it -> error(it.getStatus(), "HTTP_" + it.getStatus(), it);
            default -> {
                LOGGER.log(System.Logger.Level.ERROR, "Unexpected error", exception);
                yield new HttpError(500, new ErrorJson("INTERNAL_ERROR", "Unexpected error"));
            }
        };
    }

    private static HttpError error(int status, String code, Exception exception) {
        return new HttpError(status, new ErrorJson(code, exception.getMessage()));
    }
}
