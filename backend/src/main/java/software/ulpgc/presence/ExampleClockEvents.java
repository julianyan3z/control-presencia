package software.ulpgc.presence;

import software.ulpgc.presence.architecture.domain.attendance.ClockEvent;
import software.ulpgc.presence.architecture.domain.attendance.ClockEvent.Origin;
import software.ulpgc.presence.architecture.domain.attendance.ClockEvent.Type;
import software.ulpgc.presence.architecture.ports.out.ClockEventRepository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;

/** Clock events of the previous week, with one case of each incident to try the queries. */
final class ExampleClockEvents {
    private final ClockEventRepository events;

    ExampleClockEvents(ClockEventRepository events) {
        this.events = events;
    }

    void addWeekBefore(LocalDate today) {
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(1);
        addOfficeWeek("P001", monday);
        addRestaurantDay("P002", monday.plusDays(2));
    }

    /** Correct on Monday, late on Tuesday, early departure on Wednesday and no clock out on Thursday. */
    private void addOfficeWeek(String personId, LocalDate monday) {
        addSession(personId, monday, "07:58", "15:02");
        addSession(personId, monday.plusDays(1), "08:35", "15:00");
        addSession(personId, monday.plusDays(2), "08:00", "13:30");
        add(personId, Type.IN, monday.plusDays(3), "08:01");
    }

    private void addRestaurantDay(String personId, LocalDate date) {
        addSession(personId, date, "12:00", "16:00");
        addSession(personId, date, "20:00", "23:58");
    }

    private void addSession(String personId, LocalDate date, String in, String out) {
        add(personId, Type.IN, date, in);
        add(personId, Type.OUT, date, out);
    }

    private void add(String personId, Type type, LocalDate date, String time) {
        events.add(new ClockEvent(personId, type, date.atTime(LocalTime.parse(time)), Origin.WEB));
    }
}
