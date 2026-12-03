package ru.unievents.events.domain.exception;

public class EventFullyBookedException extends RuntimeException {
    public EventFullyBookedException(String message) {
        super(message);
    }
}
