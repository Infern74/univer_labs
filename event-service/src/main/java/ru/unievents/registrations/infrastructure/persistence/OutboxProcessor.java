package ru.unievents.registrations.infrastructure.persistence;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.unievents.messaging.broker.EventBroker;
import ru.unievents.messaging.broker.InMemoryEventBroker;
import ru.unievents.messaging.contract.RegistrationEventEnvelope;
import ru.unievents.notifications.domain.model.Notification;
import ru.unievents.notifications.domain.model.NotificationStatus;
import ru.unievents.notifications.domain.port.NotificationSender;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Component
public class OutboxProcessor {
    private static final Logger log = LoggerFactory.getLogger(OutboxProcessor.class);

    private final SpringDataOutboxEventRepository outboxRepository;
    private final NotificationSender notificationSender;
    private final EventBroker eventBroker;

    public OutboxProcessor(SpringDataOutboxEventRepository outboxRepository,
                           NotificationSender notificationSender) {
        this(outboxRepository, notificationSender, null);
    }

    @Autowired
    public OutboxProcessor(SpringDataOutboxEventRepository outboxRepository,
                           NotificationSender notificationSender,
                           EventBroker eventBroker) {
        this.outboxRepository = outboxRepository;
        this.notificationSender = notificationSender;
        this.eventBroker = eventBroker;
    }

    @Scheduled(fixedDelayString = "${unievent.outbox.interval-ms:5000}")
    @Transactional
    public int processPendingEvents() {
        List<OutboxEventJpaEntity> pending = outboxRepository.findByStatusOrderByCreatedAtAsc("PENDING");
        if (pending.isEmpty()) {
            return 0;
        }

        log.info("[OUTBOX WORKER] Found {} pending events to process", pending.size());
        int processedCount = 0;

        for (OutboxEventJpaEntity event : pending) {
            try {
                String recipientEmail = extractField(event.getPayload(), "email=", "student@sfedu.ru");
                String ticketNumber = extractField(event.getPayload(), "ticket=", "TKT-OUTBOX");
                Notification notification = new Notification(
                        null,
                        recipientEmail,
                        "Уведомление о регистрации на мероприятие",
                        event.getPayload(),
                        NotificationStatus.SENT,
                        LocalDateTime.now()
                );

                Notification result = notificationSender.send(notification);

                if (result.getStatus() == NotificationStatus.SENT) {
                    if (eventBroker != null) {
                        RegistrationEventEnvelope envelope = RegistrationEventEnvelope.v1(
                                event.getEventType(),
                                "outbox-" + event.getId() + "-" + UUID.randomUUID().toString().substring(0, 6),
                                String.valueOf(event.getAggregateId()),
                                null,
                                recipientEmail,
                                ticketNumber
                        );
                        eventBroker.publish(InMemoryEventBroker.REGISTRATION_TOPIC, envelope);
                    }
                    event.setStatus("SENT");
                    event.setProcessedAt(LocalDateTime.now());
                    processedCount++;
                    log.info("[OUTBOX DISPATCHED] Event id={} sent successfully", event.getId());
                } else {
                    event.setRetryCount(event.getRetryCount() + 1);
                    if (event.getRetryCount() >= 5) {
                        event.setStatus("FAILED");
                    }
                    log.warn("[OUTBOX RETRY] Event id={} delivery deferred (retry={})", event.getId(), event.getRetryCount());
                }
            } catch (Exception ex) {
                event.setRetryCount(event.getRetryCount() + 1);
                if (event.getRetryCount() >= 5) {
                    event.setStatus("FAILED");
                }
                log.warn("[OUTBOX ERROR] Failed to dispatch event id={}: {}", event.getId(), ex.getMessage());
            }
            outboxRepository.save(event);
        }

        return processedCount;
    }

    private String extractField(String payload, String prefix, String fallback) {
        if (payload != null && payload.contains(prefix)) {
            int start = payload.indexOf(prefix) + prefix.length();
            int end = payload.indexOf(";", start);
            if (end == -1) end = payload.length();
            return payload.substring(start, end).trim();
        }
        return fallback;
    }
}
