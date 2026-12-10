package ru.unievents.events.domain.model;

import ru.unievents.events.domain.exception.EventFullyBookedException;

public record SeatQuota(int maxSeats, int bookedSeats) {
    public SeatQuota {
        if (maxSeats <= 0) {
            throw new IllegalArgumentException("Вместимость мероприятия должна быть больше 0");
        }
        if (bookedSeats < 0 || bookedSeats > maxSeats) {
            throw new IllegalArgumentException("Забронированные места не могут быть отрицательными или превышать лимит");
        }
    }

    public boolean hasAvailableSeats() {
        return bookedSeats < maxSeats;
    }

    public int availableSeats() {
        return maxSeats - bookedSeats;
    }

    public SeatQuota reserve(String eventTitle) {
        if (!hasAvailableSeats()) {
            throw new EventFullyBookedException("Все места на мероприятие '" + eventTitle + "' уже заняты");
        }
        return new SeatQuota(maxSeats, bookedSeats + 1);
    }

    public SeatQuota release() {
        if (bookedSeats <= 0) {
            return this;
        }
        return new SeatQuota(maxSeats, bookedSeats - 1);
    }

    public SeatQuota resize(int newMaxSeats) {
        if (newMaxSeats < bookedSeats) {
            throw new IllegalArgumentException("Новый лимит мест (" + newMaxSeats + ") не может быть меньше уже занятых (" + bookedSeats + ")");
        }
        return new SeatQuota(newMaxSeats, bookedSeats);
    }
}
