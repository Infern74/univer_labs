package ru.unievents.events.infrastructure.persistence;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import ru.unievents.events.domain.model.Event;
import ru.unievents.events.domain.repository.EventRepository;

import java.util.List;
import java.util.Optional;

@Component
@Profile("!in-memory")
public class JpaEventRepositoryAdapter implements EventRepository {
    private final SpringDataEventRepository repository;

    public JpaEventRepositoryAdapter(SpringDataEventRepository repository) {
        this.repository = repository;
    }

    @Override
    public Event save(Event event) {
        EventJpaEntity entity = toEntity(event);
        EventJpaEntity saved = repository.save(entity);
        return toDomain(saved);
    }

    @Override
    public Optional<Event> findById(Long id) {
        return repository.findById(id).map(this::toDomain);
    }

    @Override
    public List<Event> findAll() {
        return repository.findAll().stream().map(this::toDomain).toList();
    }

    @Override
    public boolean existsById(Long id) {
        return repository.existsById(id);
    }

    @Override
    public long count() {
        return repository.count();
    }

    private Event toDomain(EventJpaEntity entity) {
        return new Event(
            entity.getId(),
            entity.getTitle(),
            entity.getDescription(),
            entity.getLocation(),
            entity.getStartTime(),
            entity.getMaxSeats(),
            entity.getBookedSeats()
        );
    }

    private EventJpaEntity toEntity(Event domain) {
        return new EventJpaEntity(
            domain.getId(),
            domain.getTitle(),
            domain.getDescription(),
            domain.getLocation(),
            domain.getStartTime(),
            domain.getMaxSeats(),
            domain.getBookedSeats()
        );
    }
}
