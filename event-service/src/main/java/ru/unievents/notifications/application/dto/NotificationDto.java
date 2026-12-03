package ru.unievents.notifications.application.dto;

import ru.unievents.notifications.domain.model.NotificationStatus;
import java.time.LocalDateTime;

public record NotificationDto(
    Long id,
    String recipientEmail,
    String subject,
    String message,
    NotificationStatus status,
    LocalDateTime sentAt
) {}
