package ru.unievents.registrations.domain.repository;

import ru.unievents.registrations.domain.model.Registration;

import java.util.List;
import java.util.Optional;

public interface RegistrationRepository {
    Registration save(Registration registration);
    Optional<Registration> findById(Long id);
    List<Registration> findByEventId(Long eventId);
    Optional<Registration> findByIdempotencyKey(String idempotencyKey);
    boolean existsByEventIdAndStudentEmail(Long eventId, String studentEmail);
    long count();
}
