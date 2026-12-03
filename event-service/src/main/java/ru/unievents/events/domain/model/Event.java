package ru.unievents.events.domain.model;

import java.time.LocalDateTime;
import java.util.Objects;

public class Event {
    private Long id;
    private String title;
    private String description;
    private String location;
    private LocalDateTime startTime;
    private int maxSeats;
    private int bookedSeats;

    public Event(Long id, String title, String description, String location, LocalDateTime startTime, int maxSeats, int bookedSeats) {
        if (maxSeats <= 0) {
            throw new IllegalArgumentException("Вместимость мероприятия должна быть больше 0");
        }
        if (bookedSeats < 0 || bookedSeats > maxSeats) {
            throw new IllegalArgumentException("Забронированные места не могут быть отрицательными или превышать лимит");
        }
        this.id = id;
        this.title = Objects.requireNonNull(title, "Название не может быть пустым");
        this.description = description;
        this.location = Objects.requireNonNull(location, "Место проведения не может быть пустым");
        this.startTime = Objects.requireNonNull(startTime, "Время начала не может быть пустым");
        this.maxSeats = maxSeats;
        this.bookedSeats = bookedSeats;
    }

    public boolean hasAvailableSeats() {
        return bookedSeats < maxSeats;
    }

    public void bookSeat() {
        if (!hasAvailableSeats()) {
            throw new IllegalStateException("Все места на мероприятие '" + title + "' уже заняты");
        }
        this.bookedSeats++;
    }

    public void releaseSeat() {
        if (this.bookedSeats > 0) {
            this.bookedSeats--;
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

    public int getMaxSeats() { return maxSeats; }
    public void setMaxSeats(int maxSeats) { this.maxSeats = maxSeats; }

    public int getBookedSeats() { return bookedSeats; }
}
