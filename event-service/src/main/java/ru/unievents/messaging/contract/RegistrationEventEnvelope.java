package ru.unievents.messaging.contract;

import java.time.Instant;
import java.util.UUID;

public record RegistrationEventEnvelope(
        String eventId,
        String schemaVersion,
        String eventType,
        String correlationId,
        String aggregateId,
        Long eventIdRef,
        String studentEmail,
        String ticketNumber,
        Instant occurredAt
) {
    public static final String CURRENT_SCHEMA_VERSION = "v1";

    public static RegistrationEventEnvelope v1(
            String eventType,
            String correlationId,
            String aggregateId,
            Long eventIdRef,
            String studentEmail,
            String ticketNumber
    ) {
        return new RegistrationEventEnvelope(
                UUID.randomUUID().toString(),
                CURRENT_SCHEMA_VERSION,
                eventType,
                (correlationId == null || correlationId.isBlank()) ? UUID.randomUUID().toString() : correlationId,
                aggregateId,
                eventIdRef,
                studentEmail,
                ticketNumber,
                Instant.now()
        );
    }
}
