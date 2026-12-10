package ru.unievents.eda;

import org.junit.jupiter.api.Test;
import ru.unievents.messaging.broker.IdempotentNotificationEventConsumer;
import ru.unievents.messaging.broker.InMemoryEventBroker;
import ru.unievents.messaging.broker.ProcessedEventStore;
import ru.unievents.messaging.contract.RegistrationEventEnvelope;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class EventDrivenArchitectureTest {

    @Test
    void consumerIsIdempotentByEventIdAndPreservesCorrelationId() {
        ProcessedEventStore store = new ProcessedEventStore();
        IdempotentNotificationEventConsumer consumer = new IdempotentNotificationEventConsumer(store);
        InMemoryEventBroker broker = new InMemoryEventBroker(consumer);
        broker.subscribe(InMemoryEventBroker.REGISTRATION_TOPIC, consumer::handle);

        RegistrationEventEnvelope envelope = new RegistrationEventEnvelope(
                "evt-100",
                "v1",
                "REGISTRATION_CREATED",
                "corr-abc-123",
                "reg-10",
                1L,
                "student@sfedu.ru",
                "TKT-2026-01",
                Instant.now()
        );

        broker.publish(InMemoryEventBroker.REGISTRATION_TOPIC, envelope);
        broker.publish(InMemoryEventBroker.REGISTRATION_TOPIC, envelope);

        assertEquals(1, consumer.getDeliveredEvents().size());
        assertEquals("corr-abc-123", consumer.getDeliveredEvents().get(0).correlationId());
        assertTrue(broker.getDeadLetterQueue().isEmpty());
    }

    @Test
    void outageBuffersMessagesWithoutLossAndRoutesPoisonMessagesToDlq() {
        ProcessedEventStore store = new ProcessedEventStore();
        IdempotentNotificationEventConsumer consumer = new IdempotentNotificationEventConsumer(store);
        InMemoryEventBroker broker = new InMemoryEventBroker(consumer);
        broker.subscribe(InMemoryEventBroker.REGISTRATION_TOPIC, consumer::handle);

        broker.setConsumerAvailable(false);
        for (int i = 1; i <= 5; i++) {
            broker.publish(
                    InMemoryEventBroker.REGISTRATION_TOPIC,
                    RegistrationEventEnvelope.v1("REGISTRATION_CREATED", "corr-" + i, "reg-" + i, 1L, "s" + i + "@sfedu.ru", "TKT-" + i)
            );
        }

        assertEquals(5, broker.getPendingCount(InMemoryEventBroker.REGISTRATION_TOPIC));
        assertEquals(0, consumer.getDeliveredEvents().size());

        broker.setConsumerAvailable(true);
        assertEquals(0, broker.getPendingCount(InMemoryEventBroker.REGISTRATION_TOPIC));
        assertEquals(5, consumer.getDeliveredEvents().size());

        RegistrationEventEnvelope poison = new RegistrationEventEnvelope(
                "evt-poison",
                "v99",
                "REGISTRATION_CREATED",
                "corr-bad",
                "reg-bad",
                1L,
                "broken-email",
                "",
                Instant.now()
        );
        broker.publish(InMemoryEventBroker.REGISTRATION_TOPIC, poison);

        assertEquals(1, broker.getDeadLetterQueue().size());
        assertEquals("evt-poison", broker.getDeadLetterQueue().get(0).envelope().eventId());
        assertEquals(3, broker.getDeadLetterQueue().get(0).attempts());
    }
}
