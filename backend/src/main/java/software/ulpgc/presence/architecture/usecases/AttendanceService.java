package software.ulpgc.presence.architecture.usecases;

import software.ulpgc.presence.architecture.domain.attendance.ClockEvent;
import software.ulpgc.presence.architecture.domain.attendance.TimeSheet;
import software.ulpgc.presence.architecture.domain.calendar.Person;
import software.ulpgc.presence.architecture.domain.calendar.WorkCalendar;
import software.ulpgc.presence.architecture.ports.in.AttendanceUseCases;
import software.ulpgc.presence.architecture.ports.out.ClockEventRepository;
import software.ulpgc.presence.architecture.ports.out.PersonRepository;
import software.ulpgc.presence.architecture.ports.out.WorkCalendarProvider;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/** Registers clock events using the time of the server, never the one of the client. */
public final class AttendanceService implements AttendanceUseCases {
    private final PersonRepository people;
    private final ClockEventRepository events;
    private final WorkCalendarProvider calendar;
    private final Clock clock;

    public AttendanceService(PersonRepository people, ClockEventRepository events,
                             WorkCalendarProvider calendar, Clock clock) {
        this.people = people;
        this.events = events;
        this.calendar = calendar;
        this.clock = clock;
    }

    /** Synchronized so that two simultaneous requests cannot both be accepted. */
    @Override
    public synchronized ClockEvent register(String personId, ClockEvent.Type type, ClockEvent.Origin origin) {
        Person person = findPerson(personId);
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        if (type == ClockEvent.Type.IN) requireSchedule(person, now.toLocalDate());

        ClockEvent event = new ClockEvent(personId, type, now, origin);
        timeSheetOf(personId).register(event);
        events.add(event);
        return event;
    }

    @Override
    public boolean isPresent(String personId) {
        return timeSheetOf(findPerson(personId).id()).isPresent();
    }

    private Person findPerson(String personId) {
        return people.findById(personId).orElseThrow(() -> new NotFoundException(NotFoundException.Resource.PERSON, personId));
    }

    private void requireSchedule(Person person, LocalDate date) {
        WorkCalendar current = calendar.current();
        if (current.scheduleFor(person, date).isPresent()) return;
        if (current.hasAssignmentsFor(person)) throw new DateOutOfPeriodException(person.id(), date);
        throw new NoAssignedScheduleException(person.id(), date);
    }

    private TimeSheet timeSheetOf(String personId) {
        TimeSheet timeSheet = new TimeSheet(personId);
        events.findByPerson(personId).forEach(timeSheet::register);
        return timeSheet;
    }
}
