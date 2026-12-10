package ru.unievents.registrations.domain.model;

import java.time.LocalDateTime;

public record EventSnapshot(
        Long eventId,
        String title,
        LocalDateTime startTime,
        int availableSeats
) {
    public boolean canAcceptMoreParticipants() {
        return availableSeats > 0;
    }
}
