package ru.unievents.registrations.application.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateRegistrationRequest(
    @NotNull(message = "ID мероприятия обязательно")
    Long eventId,

    @NotBlank(message = "Имя студента обязательно")
    String studentName,

    @NotBlank(message = "Email обязателен")
    @Email(message = "Некорректный формат email")
    String studentEmail
) {}
