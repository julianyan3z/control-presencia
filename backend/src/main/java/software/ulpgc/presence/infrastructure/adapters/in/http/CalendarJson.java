package software.ulpgc.presence.infrastructure.adapters.in.http;

import software.ulpgc.presence.architecture.domain.calendar.Assignment;
import software.ulpgc.presence.architecture.domain.calendar.AssignmentTarget;
import software.ulpgc.presence.architecture.domain.calendar.AssignmentTarget.ToGroup;
import software.ulpgc.presence.architecture.domain.calendar.AssignmentTarget.ToPerson;
import software.ulpgc.presence.architecture.domain.calendar.DatePeriod;
import software.ulpgc.presence.architecture.domain.calendar.Holiday;
import software.ulpgc.presence.architecture.domain.calendar.Person;
import software.ulpgc.presence.architecture.domain.calendar.ScheduleException;
import software.ulpgc.presence.architecture.domain.schedule.TimeSlot;
import software.ulpgc.presence.infrastructure.adapters.in.http.ScheduleJson.SlotJson;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** JSON forms of people, assignments, holidays and exceptions. */
final class CalendarJson {
    private CalendarJson() {}

    record PersonJson(String id, String name, String group) {
        static PersonJson from(Person person) {
            return new PersonJson(person.id(), person.name(), person.group());
        }

        Person toDomain() {
            return new Person(id, name, group);
        }
    }

    record AssignmentJson(String id, String scheduleId, String personId, String group, String from, String to) {
        static AssignmentJson from(Assignment assignment) {
            return new AssignmentJson(assignment.id(), assignment.schedule().info().id(),
                    assignment.target() instanceof ToPerson person ? person.personId() : null,
                    assignment.target() instanceof ToGroup team ? team.group() : null,
                    assignment.period().from().toString(), endOf(assignment.period()));
        }

        AssignmentTarget target() {
            if (isBlank(personId) == isBlank(group)) {
                throw new IllegalArgumentException("Exactly one of 'personId' and 'group' is required");
            }
            return isBlank(group) ? new ToPerson(personId) : new ToGroup(group);
        }

        DatePeriod period() {
            return toPeriod(from, to);
        }
    }

    record HolidayJson(String date, String name) {
        static HolidayJson from(Holiday holiday) {
            return new HolidayJson(holiday.date().toString(), holiday.name());
        }

        Holiday toDomain() {
            return new Holiday(Fields.date(date, "date"), name);
        }
    }

    record ExceptionJson(String id, String personId, String from, String to, String reason, List<SlotJson> slots) {
        static ExceptionJson from(ScheduleException exception) {
            return new ExceptionJson(exception.id(), exception.personId(), exception.period().from().toString(),
                    endOf(exception.period()), exception.reason(),
                    exception.slots().stream().map(SlotJson::from).toList());
        }

        DatePeriod period() {
            return toPeriod(from, to);
        }

        List<TimeSlot> timeSlots() {
            return slots == null ? List.of() : slots.stream().map(SlotJson::toDomain).toList();
        }
    }

    private static DatePeriod toPeriod(String from, String to) {
        return new DatePeriod(Fields.date(from, "from"), Optional.ofNullable(to).map(LocalDate::parse));
    }

    private static String endOf(DatePeriod period) {
        return period.to().map(LocalDate::toString).orElse(null);
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
