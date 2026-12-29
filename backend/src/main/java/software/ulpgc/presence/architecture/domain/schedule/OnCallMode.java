package software.ulpgc.presence.architecture.domain.schedule;

public enum OnCallMode {
    /** The person must be at the workplace for the whole duty. */
    ON_SITE,
    /** The person only has to be reachable, so not clocking in is not an absence. */
    REMOTE
}
