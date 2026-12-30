package software.ulpgc.presence.architecture.usecases;

import java.time.LocalDate;

public class NoAssignedScheduleException extends RuntimeException {
    public NoAssignedScheduleException(String personId, LocalDate date) {
        super("Person " + personId + " has no schedule assigned on " + date);
    }
}
