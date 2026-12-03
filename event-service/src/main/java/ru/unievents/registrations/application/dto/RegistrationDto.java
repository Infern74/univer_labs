package ru.unievents.registrations.application.dto;

import ru.unievents.registrations.domain.model.RegistrationStatus;
import java.time.LocalDateTime;

public record RegistrationDto(
    Long id,
    Long eventId,
    String studentName,
    String studentEmail,
    RegistrationStatus status,
    String ticketNumber,
    LocalDateTime registeredAt,
    String idempotencyKey,
    String notificationStatusNote
) {}
