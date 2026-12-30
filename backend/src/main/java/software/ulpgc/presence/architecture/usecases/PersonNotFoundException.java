package software.ulpgc.presence.architecture.usecases;

public class PersonNotFoundException extends RuntimeException {
    public PersonNotFoundException(String personId) {
        super("Person not found: " + personId);
    }
}
