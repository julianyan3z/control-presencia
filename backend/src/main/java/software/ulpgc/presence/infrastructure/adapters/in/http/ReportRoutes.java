package software.ulpgc.presence.infrastructure.adapters.in.http;

import com.google.gson.Gson;
import io.javalin.config.RoutesConfig;
import io.javalin.http.Context;
import software.ulpgc.presence.architecture.ports.in.ReportUseCases;

import java.time.LocalDate;

/** Read-only routes that receive the period in the 'from' and 'to' parameters. */
final class ReportRoutes {
    private final Gson gson;
    private final ReportUseCases reports;

    ReportRoutes(Gson gson, ReportUseCases reports) {
        this.gson = gson;
        this.reports = reports;
    }

    void addTo(RoutesConfig routes) {
        routes.get("/api/people/{id}/clock-events", this::getClockEvents);
        routes.get("/api/people/{id}/attendance", this::getAttendance);
    }

    private void getClockEvents(Context ctx) {
        var events = reports.clockEvents(ctx.pathParam("id"), date(ctx, "from"), date(ctx, "to"));
        reply(ctx, events.stream().map(ClockEventJson::from).toList());
    }

    private void getAttendance(Context ctx) {
        String personId = ctx.pathParam("id");
        var attendance = reports.attendance(personId, date(ctx, "from"), date(ctx, "to"));
        reply(ctx, AttendanceJson.from(personId, attendance));
    }

    private static LocalDate date(Context ctx, String name) {
        return Fields.date(ctx.queryParam(name), name);
    }

    private void reply(Context ctx, Object body) {
        ctx.contentType("application/json; charset=utf-8").result(gson.toJson(body));
    }
}
