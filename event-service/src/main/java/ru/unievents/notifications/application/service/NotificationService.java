package ru.unievents.notifications.application.service;

import org.springframework.stereotype.Service;
import ru.unievents.notifications.application.dto.NotificationDto;
import ru.unievents.notifications.domain.model.Notification;
import ru.unievents.notifications.domain.port.NotificationSender;

@Service
public class NotificationService {
    private final NotificationSender notificationSender;

    public NotificationService(NotificationSender notificationSender) {
        this.notificationSender = notificationSender;
    }

    public NotificationDto sendTicketNotification(String recipientEmail, String eventTitle, String ticketNumber) {
        Notification notification = new Notification(
            null,
            recipientEmail,
            "Ваш билет на мероприятие: " + eventTitle,
            "Здравствуйте! Вы успешно зарегистрированы. Номер вашего билета: " + ticketNumber,
            null,
            null
        );

        Notification sent = notificationSender.send(notification);
        return new NotificationDto(
            sent.getId(),
            sent.getRecipientEmail(),
            sent.getSubject(),
            sent.getMessage(),
            sent.getStatus(),
            sent.getSentAt()
        );
    }
}
