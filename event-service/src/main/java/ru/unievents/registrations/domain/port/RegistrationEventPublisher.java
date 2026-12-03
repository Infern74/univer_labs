package ru.unievents.registrations.domain.port;

public interface RegistrationEventPublisher {
    void publishRegistrationCreated(Long registrationId, Long eventId, String studentEmail, String ticketNumber);
}
