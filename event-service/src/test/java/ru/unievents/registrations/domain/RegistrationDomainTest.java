package ru.unievents.registrations.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.unievents.registrations.domain.model.Registration;
import ru.unievents.registrations.domain.model.RegistrationStatus;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Юнит-тесты доменной модели Registration")
class RegistrationDomainTest {

    @Test
    @DisplayName("Создание регистрации с генерацией билета и начальным статусом")
    void testRegistrationCreation() {
        Registration reg = new Registration(
                1L,
                10L,
                "Иван Иванов",
                "ivan@university.edu",
                null,
                null,
                null,
                "key-123"
        );

        assertEquals(RegistrationStatus.CONFIRMED, reg.getStatus());
        assertNotNull(reg.getTicketNumber());
        assertTrue(reg.getTicketNumber().startsWith("TKT-"));
        assertEquals("key-123", reg.getIdempotencyKey());
    }

    @Test
    @DisplayName("Отмена регистрации меняет статус на CANCELLED")
    void testCancelRegistration() {
        Registration reg = new Registration(
                1L,
                10L,
                "Петр Петров",
                "petr@university.edu",
                RegistrationStatus.CONFIRMED,
                "TKT-001",
                LocalDateTime.now(),
                null
        );

        reg.cancel();
        assertEquals(RegistrationStatus.CANCELLED, reg.getStatus());

        assertThrows(IllegalStateException.class, reg::cancel);
    }
}
