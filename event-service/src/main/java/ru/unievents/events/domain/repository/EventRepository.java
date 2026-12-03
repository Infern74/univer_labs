package ru.unievents.events.domain.repository;

import ru.unievents.events.domain.model.Event;
import java.util.List;
import java.util.Optional;

public interface EventRepository {
    Event save(Event event);
    Optional<Event> findById(Long id);
    List<Event> findAll();
    boolean existsById(Long id);
    long count();
}
