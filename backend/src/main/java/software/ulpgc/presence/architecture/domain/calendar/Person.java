package software.ulpgc.presence.architecture.domain.calendar;

/** Someone whose attendance is tracked. The group allows assigning one schedule to a whole team. */
public record Person(String id, String name, String group) {
    public Person {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Person id is required");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Person name is required");
        if (group == null || group.isBlank()) throw new IllegalArgumentException("Person group is required");
    }
}
