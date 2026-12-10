package ru.unievents.cqrs.query;

import java.time.Instant;
import java.time.LocalDateTime;

public record EventSummaryReadModel(
        Long eventId,
        String title,
        String location,
        LocalDateTime startTime,
        int maxSeats,
        int bookedSeats,
        int availableSeats,
        long confirmedRegistrations,
        long cancelledRegistrations,
        long projectionVersion,
        Instant updatedAt
) {
}
