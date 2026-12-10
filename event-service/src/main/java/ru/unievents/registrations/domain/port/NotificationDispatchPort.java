package ru.unievents.registrations.domain.port;

public interface NotificationDispatchPort {
    NotificationDispatchResult dispatchTicket(String recipientEmail, String eventTitle, String ticketNumber);

    record NotificationDispatchResult(boolean delivered, boolean degraded, String details) {}
}
