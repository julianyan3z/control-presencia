package software.ulpgc.presence.architecture.usecases;

import software.ulpgc.presence.architecture.domain.attendance.AttendanceCalculator;
import software.ulpgc.presence.architecture.domain.attendance.ClockEvent;
import software.ulpgc.presence.architecture.domain.attendance.DailyAttendance;
import software.ulpgc.presence.architecture.domain.attendance.TimeSheet;
import software.ulpgc.presence.architecture.domain.calendar.DatePeriod;
import software.ulpgc.presence.architecture.domain.calendar.Person;
import software.ulpgc.presence.architecture.ports.in.ReportUseCases;
import software.ulpgc.presence.architecture.ports.out.ClockEventRepository;
import software.ulpgc.presence.architecture.ports.out.PersonRepository;
import software.ulpgc.presence.architecture.ports.out.WorkCalendarProvider;
import software.ulpgc.presence.architecture.usecases.NotFoundException.Resource;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class ReportService implements ReportUseCases {
    private static final int MAX_YEARS = 1;

    private final PersonRepository people;
    private final ClockEventRepository events;
    private final WorkCalendarProvider calendar;
    private final Clock clock;

    public ReportService(PersonRepository people, ClockEventRepository events,
                         WorkCalendarProvider calendar, Clock clock) {
        this.people = people;
        this.events = events;
        this.calendar = calendar;
        this.clock = clock;
    }

    @Override
    public List<ClockEvent> clockEvents(String personId, LocalDate from, LocalDate to) {
        DatePeriod period = periodBetween(from, to);
        List<ClockEvent> result = new ArrayList<>();
        for (ClockEvent event : events.findByPerson(findPerson(personId).id())) {
            if (period.contains(event.at().toLocalDate())) result.add(event);
        }
        return result;
    }

    @Override
    public List<DailyAttendance> attendance(String personId, LocalDate from, LocalDate to) {
        DatePeriod period = periodBetween(from, to);
        AttendanceCalculator calculator = calculatorFor(findPerson(personId));
        List<DailyAttendance> days = new ArrayList<>();
        for (LocalDate date = from; period.contains(date); date = date.plusDays(1)) {
            days.add(calculator.on(date));
        }
        return days;
    }

    private AttendanceCalculator calculatorFor(Person person) {
        TimeSheet timeSheet = TimeSheet.of(person.id(), events.findByPerson(person.id()));
        return new AttendanceCalculator(person, calendar.current(), timeSheet.sessions(), LocalDateTime.now(clock));
    }

    private Person findPerson(String personId) {
        return people.findById(personId).orElseThrow(() -> new NotFoundException(Resource.PERSON, personId));
    }

    private static DatePeriod periodBetween(LocalDate from, LocalDate to) {
        if (to.isAfter(from.plusYears(MAX_YEARS))) {
            throw new IllegalArgumentException("The period cannot be longer than a year");
        }
        return DatePeriod.between(from, to);
    }
}
