package ru.unievents.registrations.infrastructure.persistence;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.unievents.notifications.domain.model.Notification;
import ru.unievents.notifications.domain.model.NotificationStatus;
import ru.unievents.notifications.domain.port.NotificationSender;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class OutboxProcessor {
    private static final Logger log = LoggerFactory.getLogger(OutboxProcessor.class);

    private final SpringDataOutboxEventRepository outboxRepository;
    private final NotificationSender notificationSender;

    public OutboxProcessor(SpringDataOutboxEventRepository outboxRepository,
                           NotificationSender notificationSender) {
        this.outboxRepository = outboxRepository;
        this.notificationSender = notificationSender;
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
                Notification notification = new Notification(
                        null,
                        extractEmailFromPayload(event.getPayload()),
                        "Уведомление о регистрации на мероприятие",
                        event.getPayload(),
                        NotificationStatus.SENT,
                        LocalDateTime.now()
                );

                Notification result = notificationSender.send(notification);

                if (result.getStatus() == NotificationStatus.SENT) {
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

    private String extractEmailFromPayload(String payload) {
        if (payload != null && payload.contains("email=")) {
            int start = payload.indexOf("email=") + 6;
            int end = payload.indexOf(";", start);
            if (end == -1) end = payload.length();
            return payload.substring(start, end).trim();
        }
        return "student@sfedu.ru";
    }
}
