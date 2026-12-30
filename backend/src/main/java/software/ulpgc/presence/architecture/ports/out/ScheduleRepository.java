package software.ulpgc.presence.architecture.ports.out;

import software.ulpgc.presence.architecture.domain.schedule.Schedule;

import java.util.List;
import java.util.Optional;

public interface ScheduleRepository {
    void add(Schedule schedule);

    Optional<Schedule> findById(String id);

    List<Schedule> findAll();
}
