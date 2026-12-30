package software.ulpgc.presence.infrastructure.adapters.in.http;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import io.javalin.config.RoutesConfig;
import io.javalin.http.Context;
import io.javalin.http.HttpResponseException;
import software.ulpgc.presence.architecture.domain.attendance.ClockEventRejectedException;
import software.ulpgc.presence.architecture.usecases.ConflictException;
import software.ulpgc.presence.architecture.usecases.DateOutOfPeriodException;
import software.ulpgc.presence.architecture.usecases.NoAssignedScheduleException;
import software.ulpgc.presence.architecture.usecases.NotFoundException;

import java.time.DateTimeException;

/** Says which HTTP error corresponds to each exception of the application. */
final class ErrorRoutes {
    private static final System.Logger LOGGER = System.getLogger(ErrorRoutes.class.getName());
    private final Gson gson;

    ErrorRoutes(Gson gson) {
        this.gson = gson;
    }

    void addTo(RoutesConfig routes) {
        addInvalidRequests(routes);
        addNotFound(routes);
        addConflicts(routes);
        routes.exception(Exception.class, this::replyUnexpected);
    }

    private void addInvalidRequests(RoutesConfig routes) {
        routes.exception(IllegalArgumentException.class, (e, ctx) -> reply(ctx, 400, "INVALID_DATA", e.getMessage()));
        routes.exception(DateTimeException.class, (e, ctx) -> reply(ctx, 400, "INVALID_DATA", e.getMessage()));
        routes.exception(JsonParseException.class,
                (e, ctx) -> reply(ctx, 400, "INVALID_JSON", "The body is not valid JSON"));
    }

    private void addNotFound(RoutesConfig routes) {
        routes.exception(NotFoundException.class,
                (e, ctx) -> reply(ctx, 404, e.resource() + "_NOT_FOUND", e.getMessage()));
        routes.exception(HttpResponseException.class,
                (e, ctx) -> reply(ctx, e.getStatus(), "HTTP_" + e.getStatus(), e.getMessage()));
    }

    private void addConflicts(RoutesConfig routes) {
        routes.exception(ConflictException.class, (e, ctx) -> reply(ctx, 409, "CONFLICT", e.getMessage()));
        routes.exception(ClockEventRejectedException.class,
                (e, ctx) -> reply(ctx, 409, e.reason().name(), e.getMessage()));
        routes.exception(NoAssignedScheduleException.class,
                (e, ctx) -> reply(ctx, 409, "NO_ASSIGNED_SCHEDULE", e.getMessage()));
        routes.exception(DateOutOfPeriodException.class,
                (e, ctx) -> reply(ctx, 409, "DATE_OUT_OF_PERIOD", e.getMessage()));
    }

    private void replyUnexpected(Exception exception, Context ctx) {
        LOGGER.log(System.Logger.Level.ERROR, "Unexpected error", exception);
        reply(ctx, 500, "INTERNAL_ERROR", "Unexpected error");
    }

    private void reply(Context ctx, int status, String code, String message) {
        String json = gson.toJson(new ErrorJson(code, message));
        ctx.status(status).contentType("application/json; charset=utf-8").result(json);
    }
}
