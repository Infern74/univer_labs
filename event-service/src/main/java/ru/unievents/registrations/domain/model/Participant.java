package ru.unievents.registrations.domain.model;

import java.util.Objects;

public record Participant(String fullName, StudentEmail email) {
    public Participant {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Имя участника не может быть пустым");
        }
        fullName = fullName.trim();
        Objects.requireNonNull(email, "Email участника не может быть пустым");
    }

    public static Participant of(String fullName, String email) {
        return new Participant(fullName, new StudentEmail(email));
    }
}
