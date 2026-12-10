package ru.unievents.events.domain.exception;

public class EventFullyBookedException extends IllegalStateException {
    public EventFullyBookedException(String message) {
        super(message);
    }
}
