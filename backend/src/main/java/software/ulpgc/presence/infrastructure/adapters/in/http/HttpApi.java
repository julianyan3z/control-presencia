package software.ulpgc.presence.infrastructure.adapters.in.http;

import com.google.gson.Gson;
import io.javalin.Javalin;
import io.javalin.config.RoutesConfig;
import io.javalin.http.Context;
import software.ulpgc.presence.architecture.domain.attendance.ClockEvent;
import software.ulpgc.presence.architecture.domain.calendar.Person;
import software.ulpgc.presence.architecture.domain.schedule.Schedule;
import software.ulpgc.presence.architecture.ports.in.AttendanceUseCases;
import software.ulpgc.presence.architecture.ports.in.PeopleUseCases;
import software.ulpgc.presence.architecture.ports.in.ReportUseCases;
import software.ulpgc.presence.architecture.ports.in.ScheduleUseCases;
import software.ulpgc.presence.infrastructure.adapters.in.http.CalendarJson.AssignmentJson;
import software.ulpgc.presence.infrastructure.adapters.in.http.CalendarJson.ExceptionJson;
import software.ulpgc.presence.infrastructure.adapters.in.http.CalendarJson.HolidayJson;
import software.ulpgc.presence.infrastructure.adapters.in.http.CalendarJson.PersonJson;

import java.util.Map;

/** Exposes the use cases as a JSON API. It only translates: every rule lives in the application. */
public final class HttpApi implements AutoCloseable {
    private final Gson gson = new Gson();
    private final PeopleUseCases people;
    private final ScheduleUseCases schedules;
    private final AttendanceUseCases attendance;
    private final ReportUseCases reports;
    private final Javalin server;

    public HttpApi(PeopleUseCases people, ScheduleUseCases schedules,
                   AttendanceUseCases attendance, ReportUseCases reports, String webOrigin) {
        this.people = people;
        this.schedules = schedules;
        this.attendance = attendance;
        this.reports = reports;
        this.server = Javalin.create(config -> {
            config.startup.showJavalinBanner = false;
            config.bundledPlugins.enableCors(cors -> cors.addRule(rule -> rule.allowHost(webOrigin)));
            addRoutes(config.routes);
        });
    }

    public void start(int port) {
        server.start(port);
    }

    public int port() {
        return server.port();
    }

    @Override
    public void close() {
        server.stop();
    }

    private void addRoutes(RoutesConfig routes) {
        routes.get("/api/health", ctx -> reply(ctx, 200, Map.of("status", "ok")));
        addPeopleRoutes(routes);
        addScheduleRoutes(routes);
        addCalendarRoutes(routes);
        new ReportRoutes(gson, reports).addTo(routes);
        new ErrorRoutes(gson).addTo(routes);
    }

    private void addPeopleRoutes(RoutesConfig routes) {
        routes.get("/api/people", this::listPeople);
        routes.post("/api/people", this::addPerson);
        routes.get("/api/people/{id}/presence", this::getPresence);
        routes.post("/api/clock-events", this::registerClockEvent);
    }

    private void addScheduleRoutes(RoutesConfig routes) {
        routes.get("/api/schedules", this::listSchedules);
        routes.post("/api/schedules", this::addSchedule);
        routes.get("/api/assignments", this::listAssignments);
        routes.post("/api/assignments", this::assignSchedule);
    }

    private void addCalendarRoutes(RoutesConfig routes) {
        routes.get("/api/holidays", this::listHolidays);
        routes.post("/api/holidays", this::addHoliday);
        routes.get("/api/exceptions", this::listExceptions);
        routes.post("/api/exceptions", this::addException);
    }

    private void listPeople(Context ctx) {
        reply(ctx, 200, people.findAll().stream().map(PersonJson::from).toList());
    }

    private void listSchedules(Context ctx) {
        reply(ctx, 200, schedules.findAll().stream().map(ScheduleJson::from).toList());
    }

    private void listAssignments(Context ctx) {
        reply(ctx, 200, schedules.assignments().stream().map(AssignmentJson::from).toList());
    }

    private void listHolidays(Context ctx) {
        reply(ctx, 200, schedules.holidays().stream().map(HolidayJson::from).toList());
    }

    private void listExceptions(Context ctx) {
        reply(ctx, 200, schedules.exceptions().stream().map(ExceptionJson::from).toList());
    }

    private void addPerson(Context ctx) {
        Person person = body(ctx, PersonJson.class).toDomain();
        people.add(person);
        reply(ctx, 201, PersonJson.from(person));
    }

    private void getPresence(Context ctx) {
        String personId = ctx.pathParam("id");
        reply(ctx, 200, new PresenceJson(personId, attendance.isPresent(personId)));
    }

    private void registerClockEvent(Context ctx) {
        ClockEventRequest request = body(ctx, ClockEventRequest.class);
        ClockEvent event = attendance.register(Fields.required(request.personId(), "personId"),
                Fields.option(ClockEvent.Type.class, request.type(), "type"), ClockEvent.Origin.WEB);
        reply(ctx, 201, ClockEventJson.from(event));
    }

    private void addSchedule(Context ctx) {
        Schedule schedule = body(ctx, ScheduleJson.class).toDomain();
        schedules.add(schedule);
        reply(ctx, 201, ScheduleJson.from(schedule));
    }

    private void assignSchedule(Context ctx) {
        AssignmentJson request = body(ctx, AssignmentJson.class);
        reply(ctx, 201, AssignmentJson.from(schedules.assign(
                Fields.required(request.scheduleId(), "scheduleId"), request.target(), request.period())));
    }

    private void addHoliday(Context ctx) {
        HolidayJson request = body(ctx, HolidayJson.class);
        schedules.addHoliday(request.toDomain());
        reply(ctx, 201, request);
    }

    private void addException(Context ctx) {
        ExceptionJson request = body(ctx, ExceptionJson.class);
        reply(ctx, 201, ExceptionJson.from(schedules.addException(Fields.required(request.personId(), "personId"),
                request.period(), request.reason(), request.timeSlots())));
    }

    private <T> T body(Context ctx, Class<T> type) {
        T body = gson.fromJson(ctx.body(), type);
        if (body == null) throw new IllegalArgumentException("The request needs a JSON body");
        return body;
    }

    private void reply(Context ctx, int status, Object body) {
        ctx.status(status).contentType("application/json; charset=utf-8").result(gson.toJson(body));
    }

    private record PresenceJson(String personId, boolean present) {}

    private record ClockEventRequest(String personId, String type) {}
}
