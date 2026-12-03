package ru.unievents.events.application.dto;

import java.time.LocalDateTime;

public record EventDto(
    Long id,
    String title,
    String description,
    String location,
    LocalDateTime startTime,
    int maxSeats,
    int bookedSeats,
    int availableSeats
) {}
