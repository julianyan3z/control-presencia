package software.ulpgc.presence.architecture.usecases;

import software.ulpgc.presence.architecture.domain.calendar.Assignment;
import software.ulpgc.presence.architecture.domain.calendar.AssignmentTarget;
import software.ulpgc.presence.architecture.domain.calendar.AssignmentTarget.ToPerson;
import software.ulpgc.presence.architecture.domain.calendar.DatePeriod;
import software.ulpgc.presence.architecture.domain.calendar.Holiday;
import software.ulpgc.presence.architecture.domain.calendar.ScheduleException;
import software.ulpgc.presence.architecture.domain.schedule.Schedule;
import software.ulpgc.presence.architecture.domain.schedule.TimeSlot;
import software.ulpgc.presence.architecture.ports.in.ScheduleUseCases;
import software.ulpgc.presence.architecture.ports.out.CalendarRepository;
import software.ulpgc.presence.architecture.ports.out.PersonRepository;
import software.ulpgc.presence.architecture.ports.out.ScheduleRepository;
import software.ulpgc.presence.architecture.usecases.NotFoundException.Resource;

import java.util.List;
import java.util.UUID;

/** Defines schedules and decides when and to whom they apply. */
public final class ScheduleService implements ScheduleUseCases {
    private final ScheduleRepository schedules;
    private final CalendarRepository calendar;
    private final PersonRepository people;

    public ScheduleService(ScheduleRepository schedules, CalendarRepository calendar, PersonRepository people) {
        this.schedules = schedules;
        this.calendar = calendar;
        this.people = people;
    }

    @Override
    public synchronized void add(Schedule schedule) {
        String id = schedule.info().id();
        if (schedules.findById(id).isPresent()) {
            throw new ConflictException("There is already a schedule with id " + id);
        }
        schedules.add(schedule);
    }

    @Override
    public List<Schedule> findAll() {
        return schedules.findAll();
    }

    @Override
    public synchronized Assignment assign(String scheduleId, AssignmentTarget target, DatePeriod period) {
        Schedule schedule = schedules.findById(scheduleId)
                .orElseThrow(() -> new NotFoundException(Resource.SCHEDULE, scheduleId));
        if (target instanceof ToPerson person) requirePerson(person.personId());

        Assignment assignment = new Assignment(newId(), schedule, target, period);
        if (assignments().stream().anyMatch(assignment::conflictsWith)) {
            throw new ConflictException("There is already a schedule assigned in that period");
        }
        calendar.addAssignment(assignment);
        return assignment;
    }

    @Override
    public List<Assignment> assignments() {
        return calendar.current().assignments();
    }

    @Override
    public synchronized void addHoliday(Holiday holiday) {
        if (holidays().stream().anyMatch(existing -> existing.date().equals(holiday.date()))) {
            throw new ConflictException("There is already a holiday on " + holiday.date());
        }
        calendar.addHoliday(holiday);
    }

    @Override
    public List<Holiday> holidays() {
        return calendar.holidays();
    }

    @Override
    public synchronized ScheduleException addException(String personId, DatePeriod period,
                                                       String reason, List<TimeSlot> slots) {
        requirePerson(personId);
        ScheduleException exception = new ScheduleException(newId(), personId, period, reason, slots);
        if (exceptions().stream().anyMatch(exception::conflictsWith)) {
            throw new ConflictException("The person already has an exception in that period");
        }
        calendar.addException(exception);
        return exception;
    }

    @Override
    public List<ScheduleException> exceptions() {
        return calendar.current().exceptions();
    }

    private void requirePerson(String personId) {
        if (people.findById(personId).isEmpty()) throw new NotFoundException(Resource.PERSON, personId);
    }

    private static String newId() {
        return UUID.randomUUID().toString();
    }
}
