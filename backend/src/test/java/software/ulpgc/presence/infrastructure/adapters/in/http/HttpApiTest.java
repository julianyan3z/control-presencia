package software.ulpgc.presence.infrastructure.adapters.in.http;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import software.ulpgc.presence.architecture.usecases.AttendanceService;
import software.ulpgc.presence.architecture.usecases.PeopleService;
import software.ulpgc.presence.architecture.usecases.ReportService;
import software.ulpgc.presence.architecture.usecases.ScheduleService;
import software.ulpgc.presence.infrastructure.adapters.out.sqlite.SqliteCalendarRepository;
import software.ulpgc.presence.infrastructure.adapters.out.sqlite.SqliteClockEventRepository;
import software.ulpgc.presence.infrastructure.adapters.out.sqlite.SqliteDatabase;
import software.ulpgc.presence.infrastructure.adapters.out.sqlite.SqlitePersonRepository;
import software.ulpgc.presence.infrastructure.adapters.out.sqlite.SqliteScheduleRepository;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class HttpApiTest {
    private static final String OFFICE = """
            {"id":"office","type":"CONTINUOUS","name":"Office","toleranceMinutes":10,"worksOnHolidays":false,\
            "days":["MONDAY"],"slots":[{"start":"08:00","end":"15:00"}]}""";
    private static final String WEB = "http://localhost:8081";
    private final HttpClient client = HttpClient.newHttpClient();
    private final SqliteDatabase database = new SqliteDatabase(":memory:");
    private HttpApi api;

    @BeforeEach
    void start() throws Exception {
        var people = new SqlitePersonRepository(database);
        var schedules = new SqliteScheduleRepository(database);
        var calendar = new SqliteCalendarRepository(database, schedules);
        var clock = Clock.fixed(Instant.parse("2027-01-11T08:00:00Z"), ZoneOffset.UTC);
        var events = new SqliteClockEventRepository(database);
        api = new HttpApi(new PeopleService(people), new ScheduleService(schedules, calendar, people),
                new AttendanceService(people, events, calendar, clock),
                new ReportService(people, events, calendar, clock), WEB);
        api.start(0);
        post("/api/people", "{'id':'P001','name':'Example Person','group':'office'}");
    }

    @AfterEach
    void stop() {
        api.close();
        database.close();
    }

    @Test
    void a_person_with_a_schedule_can_clock_in() throws Exception {
        assertThat(post("/api/schedules", OFFICE).statusCode()).isEqualTo(201);
        assertThat(post("/api/assignments", "{'scheduleId':'office','group':'office','from':'2027-01-01'}")
                .statusCode()).isEqualTo(201);

        HttpResponse<String> response = post("/api/clock-events", "{'personId':'P001','type':'IN'}");

        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.body()).contains("\"at\":\"2027-01-11T08:00\"");
        assertThat(get("/api/people/P001/presence").body()).contains("\"present\":true");
        assertError(post("/api/clock-events", "{'personId':'P001','type':'IN'}"), 409, "DUPLICATED");
    }

    @ParameterizedTest
    @ValueSource(strings = {OFFICE,
            """
            {"id":"shop","type":"SPLIT","name":"Shop","toleranceMinutes":5,"worksOnHolidays":true,\
            "days":["MONDAY","SATURDAY"],"slots":[{"start":"09:00","end":"13:00"},{"start":"17:00","end":"20:00"}]}""",
            """
            {"id":"ward","type":"ROTATING","name":"Ward","toleranceMinutes":5,"worksOnHolidays":true,\
            "cycleStart":"2027-01-01","shifts":[{"name":"Night","start":"23:00","end":"07:00"},{"name":"Off"}]}""",
            """
            {"id":"duty","type":"ON_CALL","name":"Duty","toleranceMinutes":5,"worksOnHolidays":true,\
            "duties":[{"start":"2027-01-11T08:00","durationMinutes":1440,"mode":"ON_SITE"}]}"""})
    void returns_schedules_as_they_were_sent(String schedule) throws Exception {
        assertThat(post("/api/schedules", schedule).statusCode()).isEqualTo(201);

        assertThat(get("/api/schedules").body()).isEqualTo("[" + schedule + "]");
    }

    @Test
    void explains_the_errors() throws Exception {
        assertError(post("/api/clock-events", "{'personId':'P999','type':'IN'}"), 404, "PERSON_NOT_FOUND");
        assertError(post("/api/clock-events", "{'personId':'P001','type':'IN'}"), 409, "NO_ASSIGNED_SCHEDULE");
        assertError(post("/api/clock-events", "{'personId':'P001','type':'OUT'}"), 409, "NOT_CLOCKED_IN");
        assertError(post("/api/clock-events", "{'personId':'P001','type':'PAUSE'}"), 400, "INVALID_DATA");
        assertError(post("/api/clock-events", "{'type':'IN'}"), 400, "INVALID_DATA");
        assertError(post("/api/clock-events", ""), 400, "INVALID_DATA");
        assertError(post("/api/clock-events", "{"), 400, "INVALID_JSON");
        assertError(post("/api/people", "{'id':'P001','name':'Other','group':'office'}"), 409, "CONFLICT");
        assertError(post("/api/holidays", "{'date':'yesterday','name':'Example'}"), 400, "INVALID_DATA");
        assertError(post("/api/assignments", "{'scheduleId':'unknown','personId':'P001','from':'2027-01-01'}"),
                404, "SCHEDULE_NOT_FOUND");
        assertError(get("/api/unknown"), 404, "HTTP_404");
    }

    @Test
    void reports_the_attendance_of_a_period() throws Exception {
        post("/api/schedules", OFFICE);
        post("/api/assignments", "{'scheduleId':'office','personId':'P001','from':'2027-01-01'}");
        post("/api/clock-events", "{'personId':'P001','type':'IN'}");

        assertThat(get("/api/people/P001/attendance?from=2027-01-04&to=2027-01-11").body())
                .startsWith("{\"personId\":\"P001\",\"expectedMinutes\":420,\"workedMinutes\":0,\"balanceMinutes\":-420")
                .contains("\"date\":\"2027-01-04\",\"status\":\"ABSENT\"")
                .contains("\"date\":\"2027-01-11\",\"status\":\"PRESENT\"");
        assertThat(get("/api/people/P001/clock-events?from=2027-01-11&to=2027-01-11").body()).contains("\"IN\"");
        assertThat(get("/api/people/P001/clock-events?from=2027-01-04&to=2027-01-10").body()).isEqualTo("[]");
    }

    @Test
    void checks_the_period_of_a_report() throws Exception {
        String path = "/api/people/P001/attendance";

        assertError(get(path), 400, "INVALID_DATA");
        assertError(get(path + "?from=2027-01-11&to=2027-01-10"), 400, "INVALID_DATA");
        assertError(get(path + "?from=2020-01-01&to=2027-01-01"), 400, "INVALID_DATA");
        assertError(get("/api/people/P999/attendance?from=2027-01-11&to=2027-01-11"), 404, "PERSON_NOT_FOUND");
    }

    @Test
    void only_accepts_the_browser_origin_of_the_webs() throws Exception {
        assertThat(getFrom(WEB).headers().firstValue("Access-Control-Allow-Origin")).contains(WEB);
        assertThat(getFrom("http://other.test").headers().firstValue("Access-Control-Allow-Origin")).isEmpty();
    }

    @Test
    void manages_holidays_and_exceptions() throws Exception {
        post("/api/holidays", "{'date':'2027-05-30','name':'Example'}");
        post("/api/exceptions", "{'personId':'P001','from':'2027-02-01','to':'2027-02-05','reason':'Leave'}");

        assertThat(get("/api/holidays").body()).contains("2027-05-30");
        assertThat(get("/api/exceptions").body()).contains("Leave", "2027-02-05", "\"slots\":[]");
    }

    private static void assertError(HttpResponse<String> response, int status, String code) {
        assertThat(response.statusCode()).isEqualTo(status);
        assertThat(response.body()).contains("\"code\":\"" + code + "\"");
    }

    private HttpResponse<String> get(String path) throws Exception {
        return client.send(request(path).build(), BodyHandlers.ofString());
    }

    private HttpResponse<String> getFrom(String origin) throws Exception {
        return client.send(request("/api/people").header("Origin", origin).build(), BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String json) throws Exception {
        return client.send(request(path).POST(BodyPublishers.ofString(json.replace('\'', '"'))).build(),
                BodyHandlers.ofString());
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + api.port() + path));
    }
}
