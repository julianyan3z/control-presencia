package software.ulpgc.presence.architecture.usecases;

/** The request is valid but contradicts data that already exists. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
