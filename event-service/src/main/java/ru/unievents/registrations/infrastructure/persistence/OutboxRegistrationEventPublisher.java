package ru.unievents.registrations.infrastructure.persistence;

import org.springframework.stereotype.Component;
import ru.unievents.registrations.domain.port.RegistrationEventPublisher;

@Component
public class OutboxRegistrationEventPublisher implements RegistrationEventPublisher {
    private final SpringDataOutboxEventRepository outboxRepository;

    public OutboxRegistrationEventPublisher(SpringDataOutboxEventRepository outboxRepository) {
        this.outboxRepository = outboxRepository;
    }

    @Override
    public void publishRegistrationCreated(Long registrationId, Long eventId, String studentEmail, String ticketNumber) {
        OutboxEventJpaEntity entity = new OutboxEventJpaEntity(
                null,
                "REGISTRATION",
                registrationId,
                "REGISTRATION_CREATED",
                "email=" + studentEmail + ";eventId=" + eventId + ";ticket=" + ticketNumber
        );
        outboxRepository.save(entity);
    }
}
