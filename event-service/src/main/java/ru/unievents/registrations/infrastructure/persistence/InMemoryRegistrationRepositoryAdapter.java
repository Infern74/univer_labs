package ru.unievents.registrations.infrastructure.persistence;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import ru.unievents.registrations.domain.model.Registration;
import ru.unievents.registrations.domain.repository.RegistrationRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Component
@Profile("in-memory")
public class InMemoryRegistrationRepositoryAdapter implements RegistrationRepository {
    private final ConcurrentHashMap<Long, Registration> storage = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

    @Override
    public Registration save(Registration registration) {
        if (registration.getId() == null) {
            registration.setId(idGenerator.getAndIncrement());
        }
        storage.put(registration.getId(), registration);
        return registration;
    }

    @Override
    public Optional<Registration> findById(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<Registration> findByEventId(Long eventId) {
        return storage.values().stream()
                .filter(r -> r.getEventId().equals(eventId))
                .toList();
    }

    @Override
    public Optional<Registration> findByIdempotencyKey(String idempotencyKey) {
        return storage.values().stream()
                .filter(r -> idempotencyKey.equals(r.getIdempotencyKey()))
                .findFirst();
    }

    @Override
    public boolean existsByEventIdAndStudentEmail(Long eventId, String studentEmail) {
        return storage.values().stream()
                .anyMatch(r -> r.getEventId().equals(eventId) && r.getStudentEmail().equalsIgnoreCase(studentEmail));
    }

    @Override
    public long count() {
        return storage.size();
    }
}
