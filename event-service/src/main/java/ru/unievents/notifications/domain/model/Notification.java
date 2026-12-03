package ru.unievents.notifications.domain.model;

import java.time.LocalDateTime;
import java.util.Objects;

public class Notification {
    private Long id;
    private String recipientEmail;
    private String subject;
    private String message;
    private NotificationStatus status;
    private LocalDateTime sentAt;

    public Notification(Long id, String recipientEmail, String subject, String message, NotificationStatus status, LocalDateTime sentAt) {
        this.id = id;
        this.recipientEmail = Objects.requireNonNull(recipientEmail, "Email получателя обязателен");
        this.subject = Objects.requireNonNull(subject, "Тема обязательна");
        this.message = Objects.requireNonNull(message, "Текст сообщения обязателен");
        this.status = status != null ? status : NotificationStatus.SENT;
        this.sentAt = sentAt != null ? sentAt : LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRecipientEmail() { return recipientEmail; }
    public String getSubject() { return subject; }
    public String getMessage() { return message; }
    public NotificationStatus getStatus() { return status; }
    public void setStatus(NotificationStatus status) { this.status = status; }
    public LocalDateTime getSentAt() { return sentAt; }
}
