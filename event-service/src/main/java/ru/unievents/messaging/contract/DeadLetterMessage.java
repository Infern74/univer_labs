package ru.unievents.messaging.contract;

import java.time.Instant;

public record DeadLetterMessage(
        RegistrationEventEnvelope envelope,
        String reason,
        Instant failedAt,
        int attempts
) {
}
