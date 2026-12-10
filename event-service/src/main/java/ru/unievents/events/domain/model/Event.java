package ru.unievents.events.domain.model;

import java.time.LocalDateTime;
import java.util.Objects;

public class Event {
    private Long id;
    private String title;
    private String description;
    private String location;
    private LocalDateTime startTime;
    private SeatQuota seatQuota;

    public Event(Long id, String title, String description, String location, LocalDateTime startTime, int maxSeats, int bookedSeats) {
        this.id = id;
        this.title = Objects.requireNonNull(title, "Название не может быть пустым");
        this.description = description;
        this.location = Objects.requireNonNull(location, "Место проведения не может быть пустым");
        this.startTime = Objects.requireNonNull(startTime, "Время начала не может быть пустым");
        this.seatQuota = new SeatQuota(maxSeats, bookedSeats);
    }

    public boolean hasAvailableSeats() {
        return seatQuota.hasAvailableSeats();
    }

    public void bookSeat() {
        this.seatQuota = seatQuota.reserve(title);
    }

    public void releaseSeat() {
        this.seatQuota = seatQuota.release();
    }

    public int getAvailableSeats() {
        return seatQuota.availableSeats();
    }

    public EventId getEventId() {
        return id != null ? new EventId(id) : null;
    }

    public SeatQuota getSeatQuota() {
        return seatQuota;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = Objects.requireNonNull(title, "Название не может быть пустым"); }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = Objects.requireNonNull(location, "Место проведения не может быть пустым"); }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = Objects.requireNonNull(startTime, "Время начала не может быть пустым"); }
    public int getMaxSeats() { return seatQuota.maxSeats(); }
    public void setMaxSeats(int maxSeats) { this.seatQuota = seatQuota.resize(maxSeats); }
    public int getBookedSeats() { return seatQuota.bookedSeats(); }
}
