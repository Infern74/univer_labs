package ru.unievents.events.domain.model;

import java.util.Objects;

public record EventId(Long value) {
    public EventId {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException("Идентификатор мероприятия должен быть положительным");
        }
    }

    @Override
    public String toString() {
        return String.valueOf(value);
    }

    public static EventId of(Long value) {
        return new EventId(Objects.requireNonNull(value));
    }
}
