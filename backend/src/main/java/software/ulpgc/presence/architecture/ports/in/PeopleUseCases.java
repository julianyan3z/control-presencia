package software.ulpgc.presence.architecture.ports.in;

import software.ulpgc.presence.architecture.domain.calendar.Person;

import java.util.List;

public interface PeopleUseCases {
    void add(Person person);

    List<Person> findAll();
}
