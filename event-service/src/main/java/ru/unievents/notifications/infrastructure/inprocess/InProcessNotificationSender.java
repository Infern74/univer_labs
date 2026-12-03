package ru.unievents.notifications.infrastructure.inprocess;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import ru.unievents.notifications.domain.model.Notification;
import ru.unievents.notifications.domain.model.NotificationStatus;
import ru.unievents.notifications.domain.port.NotificationSender;

import java.util.concurrent.atomic.AtomicLong;

@Component
@ConditionalOnProperty(name = "unievent.notifications.mode", havingValue = "in-process")
public class InProcessNotificationSender implements NotificationSender {
    private static final Logger log = LoggerFactory.getLogger(InProcessNotificationSender.class);
    private final AtomicLong idGenerator = new AtomicLong(1);

    @Override
    public Notification send(Notification notification) {
        notification.setId(idGenerator.getAndIncrement());
        notification.setStatus(NotificationStatus.SENT);
        log.info("[IN-PROCESS NOTIFICATION] Sent to {}: {}", notification.getRecipientEmail(), notification.getSubject());
        return notification;
    }
}
