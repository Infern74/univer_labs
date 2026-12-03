package ru.unievents.registrations.infrastructure.persistence;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import ru.unievents.registrations.domain.model.Registration;
import ru.unievents.registrations.domain.repository.RegistrationRepository;

import java.util.List;
import java.util.Optional;

@Component
@Profile("!in-memory")
public class JpaRegistrationRepositoryAdapter implements RegistrationRepository {
    private final SpringDataRegistrationRepository repository;

    public JpaRegistrationRepositoryAdapter(SpringDataRegistrationRepository repository) {
        this.repository = repository;
    }

    @Override
    public Registration save(Registration domain) {
        RegistrationJpaEntity entity = toEntity(domain);
        RegistrationJpaEntity saved = repository.save(entity);
        return toDomain(saved);
    }

    @Override
    public Optional<Registration> findById(Long id) {
        return repository.findById(id).map(this::toDomain);
    }

    @Override
    public List<Registration> findByEventId(Long eventId) {
        return repository.findByEventId(eventId).stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<Registration> findByIdempotencyKey(String idempotencyKey) {
        return repository.findByIdempotencyKey(idempotencyKey).map(this::toDomain);
    }

    @Override
    public boolean existsByEventIdAndStudentEmail(Long eventId, String studentEmail) {
        return repository.existsByEventIdAndStudentEmail(eventId, studentEmail);
    }

    @Override
    public long count() {
        return repository.count();
    }

    private Registration toDomain(RegistrationJpaEntity e) {
        return new Registration(
            e.getId(),
            e.getEventId(),
            e.getStudentName(),
            e.getStudentEmail(),
            e.getStatus(),
            e.getTicketNumber(),
            e.getRegisteredAt(),
            e.getIdempotencyKey()
        );
    }

    private RegistrationJpaEntity toEntity(Registration d) {
        return new RegistrationJpaEntity(
            d.getId(),
            d.getEventId(),
            d.getStudentName(),
            d.getStudentEmail(),
            d.getStatus(),
            d.getTicketNumber(),
            d.getRegisteredAt(),
            d.getIdempotencyKey()
        );
    }
}
