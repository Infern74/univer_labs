package ru.unievents.registrations.application.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.unievents.registrations.application.dto.CreateRegistrationRequest;
import ru.unievents.registrations.application.dto.RegistrationDto;
import ru.unievents.registrations.domain.exception.DuplicateRegistrationException;
import ru.unievents.registrations.domain.model.EventSnapshot;
import ru.unievents.registrations.domain.model.Registration;
import ru.unievents.registrations.domain.model.RegistrationStatus;
import ru.unievents.registrations.domain.port.EventCatalogPort;
import ru.unievents.registrations.domain.port.NotificationDispatchPort;
import ru.unievents.registrations.domain.port.NotificationDispatchPort.NotificationDispatchResult;
import ru.unievents.registrations.domain.port.RegistrationEventPublisher;
import ru.unievents.registrations.domain.repository.RegistrationRepository;

import java.util.List;
import java.util.Optional;

@Service
public class RegistrationService {
    private static final Logger log = LoggerFactory.getLogger(RegistrationService.class);

    private final RegistrationRepository registrationRepository;
    private final EventCatalogPort eventCatalogPort;
    private final NotificationDispatchPort notificationDispatchPort;
    private final RegistrationEventPublisher eventPublisher;

    public RegistrationService(
            RegistrationRepository registrationRepository,
            EventCatalogPort eventCatalogPort,
            NotificationDispatchPort notificationDispatchPort,
            RegistrationEventPublisher eventPublisher) {
        this.registrationRepository = registrationRepository;
        this.eventCatalogPort = eventCatalogPort;
        this.notificationDispatchPort = notificationDispatchPort;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public RegistrationDto register(CreateRegistrationRequest request, String idempotencyKey) {
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            Optional<Registration> existing = registrationRepository.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                log.info("[IDEMPOTENCY] Re-returning existing registration id={} for key={}", existing.get().getId(), idempotencyKey);
                return toDto(existing.get(), "Idempotent response: previously created registration");
            }
        }

        EventSnapshot snapshot = eventCatalogPort.loadSnapshot(request.eventId());

        if (registrationRepository.existsByEventIdAndStudentEmail(request.eventId(), request.studentEmail())) {
            throw new DuplicateRegistrationException("Студент " + request.studentEmail() + " уже зарегистрирован на это мероприятие");
        }

        snapshot = eventCatalogPort.reserveSeat(snapshot.eventId());

        Registration registration = new Registration(
                null,
                snapshot.eventId(),
                request.studentName(),
                request.studentEmail(),
                RegistrationStatus.CONFIRMED,
                null,
                null,
                idempotencyKey
        );
        Registration savedRegistration = registrationRepository.save(registration);

        if (eventPublisher != null) {
            eventPublisher.publishRegistrationCreated(
                    savedRegistration.getId(),
                    snapshot.eventId(),
                    savedRegistration.getStudentEmail(),
                    savedRegistration.getTicketNumber()
            );
        }

        String noteInfo = "Notification sent successfully";
        try {
            NotificationDispatchResult notificationResult = notificationDispatchPort.dispatchTicket(
                    savedRegistration.getStudentEmail(),
                    snapshot.title(),
                    savedRegistration.getTicketNumber()
            );

            if (notificationResult.degraded()) {
                savedRegistration.setStatus(RegistrationStatus.DEGRADED_NOTIFICATION);
                registrationRepository.save(savedRegistration);
                noteInfo = "Notification service unavailable; registration confirmed with degraded notification status";
            }
        } catch (Exception ex) {
            log.warn("Failed to notify student {}: {}", request.studentEmail(), ex.getMessage());
            savedRegistration.setStatus(RegistrationStatus.DEGRADED_NOTIFICATION);
            registrationRepository.save(savedRegistration);
            noteInfo = "Notification failed: " + ex.getMessage();
        }

        return toDto(savedRegistration, noteInfo);
    }

    @Transactional(readOnly = true)
    public RegistrationDto getRegistrationById(Long id) {
        Registration reg = registrationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Регистрация #" + id + " не найдена"));
        return toDto(reg, "Loaded");
    }

    @Transactional(readOnly = true)
    public List<RegistrationDto> getRegistrationsForEvent(Long eventId) {
        return registrationRepository.findByEventId(eventId).stream()
                .map(r -> toDto(r, "Loaded"))
                .toList();
    }

    @Transactional
    public void cancelRegistration(Long id) {
        Registration reg = registrationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Регистрация #" + id + " не найдена"));

        reg.cancel();
        registrationRepository.save(reg);
        eventCatalogPort.releaseSeat(reg.getEventId());
    }

    private RegistrationDto toDto(Registration reg, String note) {
        return new RegistrationDto(
                reg.getId(),
                reg.getEventId(),
                reg.getStudentName(),
                reg.getStudentEmail(),
                reg.getStatus(),
                reg.getTicketNumber(),
                reg.getRegisteredAt(),
                reg.getIdempotencyKey(),
                note
        );
    }
}
