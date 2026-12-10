package ru.unievents.cqrs.command;

public record CommandResult(
        Long registrationId,
        Long eventId,
        String ticketNumber,
        String status,
        long projectionVersion,
        String message
) {
}
