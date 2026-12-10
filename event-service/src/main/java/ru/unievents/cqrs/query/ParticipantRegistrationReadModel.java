package ru.unievents.cqrs.query;

import java.time.LocalDateTime;

public record ParticipantRegistrationReadModel(
        Long registrationId,
        Long eventId,
        String eventTitle,
        String studentName,
        String studentEmail,
        String ticketNumber,
        String status,
        LocalDateTime registeredAt
) {
}
