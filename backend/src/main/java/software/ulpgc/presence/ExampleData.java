package software.ulpgc.presence;

import software.ulpgc.presence.architecture.domain.calendar.AssignmentTarget;
import software.ulpgc.presence.architecture.domain.calendar.AssignmentTarget.ToGroup;
import software.ulpgc.presence.architecture.domain.calendar.AssignmentTarget.ToPerson;
import software.ulpgc.presence.architecture.domain.calendar.DatePeriod;
import software.ulpgc.presence.architecture.domain.calendar.Holiday;
import software.ulpgc.presence.architecture.domain.calendar.Person;
import software.ulpgc.presence.architecture.domain.schedule.ContinuousSchedule;
import software.ulpgc.presence.architecture.domain.schedule.OnCallDuty;
import software.ulpgc.presence.architecture.domain.schedule.OnCallMode;
import software.ulpgc.presence.architecture.domain.schedule.OnCallSchedule;
import software.ulpgc.presence.architecture.domain.schedule.RotatingShiftSchedule;
import software.ulpgc.presence.architecture.domain.schedule.Schedule;
import software.ulpgc.presence.architecture.domain.schedule.ScheduleInfo;
import software.ulpgc.presence.architecture.domain.schedule.Shift;
import software.ulpgc.presence.architecture.domain.schedule.SplitSchedule;
import software.ulpgc.presence.architecture.domain.schedule.TimeSlot;
import software.ulpgc.presence.architecture.ports.in.PeopleUseCases;
import software.ulpgc.presence.architecture.ports.in.ScheduleUseCases;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;

/** Fictional people with one schedule of each type, added only when the database is empty. */
final class ExampleData {
    private final PeopleUseCases people;
    private final ScheduleUseCases schedules;
    private final ExampleClockEvents clockEvents;

    ExampleData(PeopleUseCases people, ScheduleUseCases schedules, ExampleClockEvents clockEvents) {
        this.people = people;
        this.schedules = schedules;
        this.clockEvents = clockEvents;
    }

    void addIfEmpty(LocalDate today) {
        if (!people.findAll().isEmpty() || !schedules.findAll().isEmpty()) return;
        addPeople();
        addSchedules(today);
        addHolidays(today.getYear());
        addHolidays(today.getYear() + 1);
        clockEvents.addWeekBefore(today);
    }

    private void addPeople() {
        people.add(new Person("P001", "Persona Oficina", "oficina"));
        people.add(new Person("P002", "Persona Restaurante", "restaurante"));
        people.add(new Person("P003", "Persona Planta", "hospital"));
        people.add(new Person("P004", "Persona Guardia", "hospital"));
    }

    private void addSchedules(LocalDate today) {
        LocalDate start = today.minusMonths(1);
        assign(office(), new ToGroup("oficina"), start);
        assign(restaurant(), new ToGroup("restaurante"), start);
        assign(hospitalWard(start), new ToGroup("hospital"), start);
        assign(hospitalOnCall(today), new ToPerson("P004"), start);
    }

    private void addHolidays(int year) {
        schedules.addHoliday(new Holiday(LocalDate.of(year, 1, 1), "Año Nuevo"));
        schedules.addHoliday(new Holiday(LocalDate.of(year, 5, 30), "Día de Canarias"));
        schedules.addHoliday(new Holiday(LocalDate.of(year, 12, 25), "Navidad"));
    }

    private void assign(Schedule schedule, AssignmentTarget target, LocalDate start) {
        schedules.add(schedule);
        schedules.assign(schedule.info().id(), target, DatePeriod.since(start));
    }

    private static Schedule office() {
        return new ContinuousSchedule(new ScheduleInfo("oficina", "Oficina, jornada continua", 10, false),
                EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), TimeSlot.of("08:00", "15:00"));
    }

    private static Schedule restaurant() {
        return new SplitSchedule(new ScheduleInfo("restaurante", "Restaurante, mediodía y noche", 5, true),
                EnumSet.range(DayOfWeek.WEDNESDAY, DayOfWeek.SUNDAY),
                List.of(TimeSlot.of("12:00", "16:00"), TimeSlot.of("20:00", "00:00")));
    }

    private static Schedule hospitalWard(LocalDate start) {
        return new RotatingShiftSchedule(new ScheduleInfo("planta", "Hospital, turnos de planta", 5, true), start,
                List.of(Shift.work("Mañana", TimeSlot.of("07:00", "15:00")),
                        Shift.work("Tarde", TimeSlot.of("15:00", "23:00")),
                        Shift.work("Noche", TimeSlot.of("23:00", "07:00")),
                        Shift.dayOff(), Shift.dayOff()));
    }

    private static Schedule hospitalOnCall(LocalDate today) {
        return new OnCallSchedule(new ScheduleInfo("guardias", "Hospital, guardias médicas", 15, true), List.of(
                new OnCallDuty(today.atTime(8, 0), Duration.ofHours(24), OnCallMode.ON_SITE),
                new OnCallDuty(today.plusDays(4).atTime(8, 0), Duration.ofHours(24), OnCallMode.REMOTE)));
    }
}
