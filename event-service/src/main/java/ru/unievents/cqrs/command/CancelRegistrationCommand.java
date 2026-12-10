package ru.unievents.cqrs.command;

import jakarta.validation.constraints.NotNull;

public record CancelRegistrationCommand(@NotNull Long registrationId) {
}
