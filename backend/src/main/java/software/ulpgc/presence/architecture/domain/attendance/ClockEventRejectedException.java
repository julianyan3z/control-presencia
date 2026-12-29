package software.ulpgc.presence.architecture.domain.attendance;

public class ClockEventRejectedException extends RuntimeException {
    public enum Reason { DUPLICATED, OUT_OF_ORDER, ALREADY_CLOCKED_IN, NOT_CLOCKED_IN }

    private final Reason reason;

    public ClockEventRejectedException(Reason reason) {
        super("Clock event rejected: " + reason);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
