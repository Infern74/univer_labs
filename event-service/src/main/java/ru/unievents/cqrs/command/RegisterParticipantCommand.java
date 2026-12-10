package ru.unievents.cqrs.command;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RegisterParticipantCommand(
        @NotNull Long eventId,
        @NotBlank String studentName,
        @NotBlank @Email String studentEmail,
        String idempotencyKey
) {
}
