package ru.unievents.events.application.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record CreateEventRequest(
    @NotBlank(message = "Название мероприятия обязательно")
    String title,

    String description,

    @NotBlank(message = "Место проведения обязательно")
    String location,

    @NotNull(message = "Время начала обязательно")
    LocalDateTime startTime,

    @Min(value = 1, message = "Вместимость должна быть не менее 1 места")
    int maxSeats
) {}
