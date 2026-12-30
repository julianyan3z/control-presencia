package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.domain.calendar.Person;

import java.util.List;
import java.util.Optional;

public interface PersonRepository {
    void add(Person person);

    Optional<Person> findById(String id);

    List<Person> findAll();
}
