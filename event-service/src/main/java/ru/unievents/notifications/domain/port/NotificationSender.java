package ru.unievents.notifications.domain.port;

import ru.unievents.notifications.domain.model.Notification;

public interface NotificationSender {
    Notification send(Notification notification);
}
