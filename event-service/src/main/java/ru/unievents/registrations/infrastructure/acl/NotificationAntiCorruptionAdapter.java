package ru.unievents.registrations.infrastructure.acl;

import org.springframework.stereotype.Component;
import ru.unievents.notifications.application.dto.NotificationDto;
import ru.unievents.notifications.application.service.NotificationService;
import ru.unievents.notifications.domain.model.NotificationStatus;
import ru.unievents.registrations.domain.port.NotificationDispatchPort;

@Component
public class NotificationAntiCorruptionAdapter implements NotificationDispatchPort {
    private final NotificationService notificationService;

    public NotificationAntiCorruptionAdapter(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    public NotificationDispatchResult dispatchTicket(String recipientEmail, String eventTitle, String ticketNumber) {
        NotificationDto dto = notificationService.sendTicketNotification(recipientEmail, eventTitle, ticketNumber);
        boolean degraded = dto.status() == NotificationStatus.DEGRADED || dto.status() == NotificationStatus.FAILED;
        return new NotificationDispatchResult(!degraded, degraded, dto.message());
    }
}
