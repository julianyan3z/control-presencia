package software.ulpgc.presence;

import software.ulpgc.presence.architecture.usecases.AttendanceService;
import software.ulpgc.presence.architecture.usecases.PeopleService;
import software.ulpgc.presence.architecture.usecases.ReportService;
import software.ulpgc.presence.architecture.usecases.ScheduleService;
import software.ulpgc.presence.infrastructure.adapters.in.http.HttpApi;
import software.ulpgc.presence.infrastructure.adapters.out.sqlite.SqliteCalendarRepository;
import software.ulpgc.presence.infrastructure.adapters.out.sqlite.SqliteClockEventRepository;
import software.ulpgc.presence.infrastructure.adapters.out.sqlite.SqliteDatabase;
import software.ulpgc.presence.infrastructure.adapters.out.sqlite.SqlitePersonRepository;
import software.ulpgc.presence.infrastructure.adapters.out.sqlite.SqliteScheduleRepository;

import java.time.Clock;
import java.time.LocalDate;

/** Creates every piece of the application and connects them. */
public final class Main {
    public static void main(String[] args) {
        Configuration configuration = Configuration.from(System.getenv());
        SqliteDatabase database = new SqliteDatabase(configuration.databaseFile());
        HttpApi api = createApi(configuration, database);
        closeOnExit(api, database);
        api.start(configuration.port());
    }

    private static HttpApi createApi(Configuration configuration, SqliteDatabase database) {
        Clock clock = Clock.system(configuration.zone());
        var personRepository = new SqlitePersonRepository(database);
        var scheduleRepository = new SqliteScheduleRepository(database);
        var calendarRepository = new SqliteCalendarRepository(database, scheduleRepository);
        var clockEventRepository = new SqliteClockEventRepository(database);

        var people = new PeopleService(personRepository);
        var schedules = new ScheduleService(scheduleRepository, calendarRepository, personRepository);
        var attendance = new AttendanceService(personRepository, clockEventRepository, calendarRepository, clock);
        var reports = new ReportService(personRepository, clockEventRepository, calendarRepository, clock);
        if (configuration.exampleData()) {
            new ExampleData(people, schedules, new ExampleClockEvents(clockEventRepository))
                    .addIfEmpty(LocalDate.now(clock));
        }
        return new HttpApi(people, schedules, attendance, reports, configuration.webOrigin());
    }

    private static void closeOnExit(HttpApi api, SqliteDatabase database) {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            api.close();
            database.close();
        }));
    }
}
