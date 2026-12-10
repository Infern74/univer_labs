package ru.unievents.registrations.domain.model;

import java.util.Locale;
import java.util.regex.Pattern;

public record StudentEmail(String value) {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    public StudentEmail {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Email студента не может быть пустым");
        }
        String trimmed = value.trim();
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("Некорректный формат email: " + value);
        }
        value = trimmed;
    }

    public String normalized() {
        return value.toLowerCase(Locale.ROOT);
    }

    @Override
    public String toString() {
        return value;
    }
}
