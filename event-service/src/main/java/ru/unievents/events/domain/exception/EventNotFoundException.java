package ru.unievents.events.domain.exception;

public class EventNotFoundException extends RuntimeException {
    public EventNotFoundException(Long eventId) {
        super("Мероприятие с идентификатором " + eventId + " не найдено");
    }
}
