package software.ulpgc.presence.architecture.usecases;

import software.ulpgc.presence.architecture.domain.calendar.Person;
import software.ulpgc.presence.architecture.ports.in.PeopleUseCases;
import software.ulpgc.presence.architecture.ports.out.PersonRepository;

import java.util.List;

public final class PeopleService implements PeopleUseCases {
    private final PersonRepository people;

    public PeopleService(PersonRepository people) {
        this.people = people;
    }

    @Override
    public synchronized void add(Person person) {
        if (people.findById(person.id()).isPresent()) {
            throw new ConflictException("There is already a person with id " + person.id());
        }
        people.add(person);
    }

    @Override
    public List<Person> findAll() {
        return people.findAll();
    }
}
