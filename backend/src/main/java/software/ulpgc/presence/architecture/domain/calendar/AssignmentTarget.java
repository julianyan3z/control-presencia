package software.ulpgc.presence.architecture.domain.calendar;

/** Who receives a schedule: one person or everyone in a group. */
public sealed interface AssignmentTarget {
    boolean includes(Person person);

    record ToPerson(String personId) implements AssignmentTarget {
        @Override
        public boolean includes(Person person) {
            return person.id().equals(personId);
        }
    }

    record ToGroup(String group) implements AssignmentTarget {
        @Override
        public boolean includes(Person person) {
            return person.group().equals(group);
        }
    }
}
