package ru.unievents.registrations.domain.model;

import java.util.UUID;

public record TicketCode(String value) {
    public TicketCode {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Код билета не может быть пустым");
        }
        value = value.trim();
    }

    public static TicketCode generate() {
        return new TicketCode("TKT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
    }

    @Override
    public String toString() {
        return value;
    }
}
