package ru.unievents.messaging.broker;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import ru.unievents.messaging.contract.DeadLetterMessage;
import ru.unievents.messaging.contract.RegistrationEventEnvelope;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

@Component
public class InMemoryEventBroker implements EventBroker {
    private static final Logger log = LoggerFactory.getLogger(InMemoryEventBroker.class);
    public static final String REGISTRATION_TOPIC = "unievents.registrations";
    private static final int MAX_ATTEMPTS = 3;

    private final IdempotentNotificationEventConsumer defaultConsumer;
    private final Map<String, Queue<RegistrationEventEnvelope>> topics = new ConcurrentHashMap<>();
    private final Map<String, List<Consumer<RegistrationEventEnvelope>>> subscribers = new ConcurrentHashMap<>();
    private final List<DeadLetterMessage> deadLetterQueue = new CopyOnWriteArrayList<>();
    private final AtomicBoolean consumerAvailable = new AtomicBoolean(true);

    public InMemoryEventBroker(IdempotentNotificationEventConsumer defaultConsumer) {
        this.defaultConsumer = defaultConsumer;
    }

    @PostConstruct
    void initDefaultSubscriptions() {
        subscribe(REGISTRATION_TOPIC, defaultConsumer::handle);
    }

    @Override
    public void publish(String topic, RegistrationEventEnvelope envelope) {
        Queue<RegistrationEventEnvelope> queue = topics.computeIfAbsent(topic, t -> new ConcurrentLinkedQueue<>());
        queue.add(envelope);
        log.debug("[EDA BROKER] Enqueued eventId={} correlationId={} topic={}",
                envelope.eventId(), envelope.correlationId(), topic);
        if (consumerAvailable.get()) {
            drain(topic);
        }
    }

    @Override
    public void subscribe(String topic, Consumer<RegistrationEventEnvelope> consumer) {
        subscribers.computeIfAbsent(topic, t -> new CopyOnWriteArrayList<>()).add(consumer);
    }

    @Override
    public int drain(String topic) {
        if (!consumerAvailable.get()) {
            return 0;
        }
        Queue<RegistrationEventEnvelope> queue = topics.get(topic);
        if (queue == null || queue.isEmpty()) {
            return 0;
        }
        List<Consumer<RegistrationEventEnvelope>> handlers = subscribers.getOrDefault(topic, List.of());
        int delivered = 0;

        while (consumerAvailable.get()) {
            RegistrationEventEnvelope envelope = queue.poll();
            if (envelope == null) {
                break;
            }
            boolean handled = deliverWithRetry(handlers, envelope);
            if (handled) {
                delivered++;
            }
        }
        return delivered;
    }

    private boolean deliverWithRetry(List<Consumer<RegistrationEventEnvelope>> handlers, RegistrationEventEnvelope envelope) {
        Exception lastError = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                for (Consumer<RegistrationEventEnvelope> handler : handlers) {
                    handler.accept(envelope);
                }
                return true;
            } catch (Exception ex) {
                lastError = ex;
                log.warn("[EDA RETRY] attempt={}/{} eventId={} correlationId={} error={}",
                        attempt, MAX_ATTEMPTS, envelope.eventId(), envelope.correlationId(), ex.getMessage());
            }
        }
        String reason = lastError != null ? lastError.getMessage() : "Unknown consumer failure";
        deadLetterQueue.add(new DeadLetterMessage(envelope, reason, Instant.now(), MAX_ATTEMPTS));
        log.error("[EDA DLQ] Moved poison eventId={} correlationId={} reason={}",
                envelope.eventId(), envelope.correlationId(), reason);
        return false;
    }

    @Override
    public void setConsumerAvailable(boolean available) {
        consumerAvailable.set(available);
        if (available) {
            topics.keySet().forEach(this::drain);
        }
    }

    @Override
    public boolean isConsumerAvailable() {
        return consumerAvailable.get();
    }

    @Override
    public int getPendingCount(String topic) {
        Queue<RegistrationEventEnvelope> queue = topics.get(topic);
        return queue != null ? queue.size() : 0;
    }

    @Override
    public List<DeadLetterMessage> getDeadLetterQueue() {
        return List.copyOf(deadLetterQueue);
    }

    @Override
    public void clear() {
        topics.clear();
        deadLetterQueue.clear();
        consumerAvailable.set(true);
    }
}
