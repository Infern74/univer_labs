package ru.unievents.registrations.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SpringDataRegistrationRepository extends JpaRepository<RegistrationJpaEntity, Long> {
    List<RegistrationJpaEntity> findByEventId(Long eventId);
    Optional<RegistrationJpaEntity> findByIdempotencyKey(String idempotencyKey);
    boolean existsByEventIdAndStudentEmail(Long eventId, String studentEmail);
}
