package ru.unievents.messaging.broker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import ru.unievents.messaging.contract.RegistrationEventEnvelope;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class IdempotentNotificationEventConsumer {
    private static final Logger log = LoggerFactory.getLogger(IdempotentNotificationEventConsumer.class);

    private final ProcessedEventStore processedEventStore;
    private final List<RegistrationEventEnvelope> deliveredEvents = new CopyOnWriteArrayList<>();

    public IdempotentNotificationEventConsumer(ProcessedEventStore processedEventStore) {
        this.processedEventStore = processedEventStore;
    }

    public boolean handle(RegistrationEventEnvelope envelope) {
        if (envelope == null) {
            throw new IllegalArgumentException("Envelope cannot be null");
        }
        if (!"v1".equals(envelope.schemaVersion()) && !"v2".equals(envelope.schemaVersion())) {
            throw new IllegalArgumentException("Unsupported schemaVersion: " + envelope.schemaVersion());
        }
        if (envelope.studentEmail() == null || !envelope.studentEmail().contains("@")) {
            throw new IllegalArgumentException("Poison message: invalid studentEmail=" + envelope.studentEmail());
        }
        if (envelope.ticketNumber() == null || envelope.ticketNumber().isBlank()) {
            throw new IllegalArgumentException("Poison message: empty ticketNumber");
        }

        if (!processedEventStore.markIfNew(envelope.eventId())) {
            log.info("[EDA CONSUMER] Duplicate eventId={} correlationId={} skipped",
                    envelope.eventId(), envelope.correlationId());
            return false;
        }

        deliveredEvents.add(envelope);
        log.info("[EDA CONSUMER] Processed type={} version={} eventId={} correlationId={} recipient={}",
                envelope.eventType(),
                envelope.schemaVersion(),
                envelope.eventId(),
                envelope.correlationId(),
                envelope.studentEmail());
        return true;
    }

    public List<RegistrationEventEnvelope> getDeliveredEvents() {
        return List.copyOf(deliveredEvents);
    }

    public void reset() {
        deliveredEvents.clear();
        processedEventStore.clear();
    }
}
