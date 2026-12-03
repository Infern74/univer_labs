package ru.unievents.notification.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;

public class NotificationRecord {
    public record SendRequest(
        @NotBlank(message = "Email обязателен")
        @Email(message = "Некорректный email")
        String recipientEmail,

        @NotBlank(message = "Тема обязательна")
        String subject,

        @NotBlank(message = "Текст сообщения обязателен")
        String message
    ) {}

    public record Response(
        Long id,
        String recipientEmail,
        String subject,
        String message,
        String status,
        LocalDateTime sentAt
    ) {}
}
