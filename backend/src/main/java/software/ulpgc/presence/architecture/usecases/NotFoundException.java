package software.ulpgc.presence.architecture.usecases;

/** Something referenced by the request does not exist. */
public class NotFoundException extends RuntimeException {
    public enum Resource { PERSON, SCHEDULE }

    private final Resource resource;

    public NotFoundException(Resource resource, String id) {
        super(resource + " not found: " + id);
        this.resource = resource;
    }

    public Resource resource() {
        return resource;
    }
}
