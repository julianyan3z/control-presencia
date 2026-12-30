package software.ulpgc.presence.architecture.usecases;

import java.time.LocalDate;

/** The person has schedules assigned, but none of them covers the date. */
public class DateOutOfPeriodException extends RuntimeException {
    public DateOutOfPeriodException(String personId, LocalDate date) {
        super("The schedules of person " + personId + " do not cover " + date);
    }
}
