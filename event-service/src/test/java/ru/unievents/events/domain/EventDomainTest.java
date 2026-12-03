package ru.unievents.events.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.unievents.events.domain.model.Event;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Юнит-тесты доменной модели Event (ЛР1 Clean Architecture)")
class EventDomainTest {

    @Test
    @DisplayName("Успешное создание мероприятия и бронирование мест")
    void testBookSeatSuccess() {
        Event event = new Event(
                1L,
                "Java 21 Clean Architecture Workshop",
                "Описание",
                "Аудитория 101",
                LocalDateTime.now().plusDays(1),
                2,
                0
        );

        assertTrue(event.hasAvailableSeats());
        assertEquals(0, event.getBookedSeats());

        event.bookSeat();
        assertEquals(1, event.getBookedSeats());
        assertTrue(event.hasAvailableSeats());

        event.bookSeat();
        assertEquals(2, event.getBookedSeats());
        assertFalse(event.hasAvailableSeats());
    }

    @Test
    @DisplayName("Исключение при попытке бронирования, если все места заняты")
    void testBookSeatWhenFullyBooked() {
        Event event = new Event(
                1L,
                "Microservice Meetup",
                "Описание",
                "Online",
                LocalDateTime.now().plusDays(2),
                1,
                1
        );

        assertFalse(event.hasAvailableSeats());
        IllegalStateException ex = assertThrows(IllegalStateException.class, event::bookSeat);
        assertTrue(ex.getMessage().contains("уже заняты"));
    }

    @Test
    @DisplayName("Освобождение места при отмене")
    void testReleaseSeat() {
        Event event = new Event(
                1L,
                "Hackathon",
                "Описание",
                "Зал",
                LocalDateTime.now().plusDays(3),
                10,
                3
        );

        event.releaseSeat();
        assertEquals(2, event.getBookedSeats());
    }

    @Test
    @DisplayName("Валидация некорректных параметров при создании мероприятия")
    void testInvalidParameters() {
        assertThrows(IllegalArgumentException.class, () ->
                new Event(1L, "Test", "Desc", "Loc", LocalDateTime.now(), 0, 0)
        );

        assertThrows(IllegalArgumentException.class, () ->
                new Event(1L, "Test", "Desc", "Loc", LocalDateTime.now(), 10, 15)
        );
    }
}
