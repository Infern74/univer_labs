package ru.unievents.registrations.domain.model;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public class Registration {
    private Long id;
    private Long eventId;
    private String studentName;
    private String studentEmail;
    private RegistrationStatus status;
    private String ticketNumber;
    private LocalDateTime registeredAt;
    private String idempotencyKey;

    public Registration(Long id, Long eventId, String studentName, String studentEmail, RegistrationStatus status, String ticketNumber, LocalDateTime registeredAt, String idempotencyKey) {
        this.id = id;
        this.eventId = Objects.requireNonNull(eventId, "ID мероприятия обязателен");
        this.studentName = Objects.requireNonNull(studentName, "Имя студента обязательно");
        this.studentEmail = Objects.requireNonNull(studentEmail, "Email студента обязателен");
        this.status = status != null ? status : RegistrationStatus.CONFIRMED;
        this.ticketNumber = ticketNumber != null ? ticketNumber : "TKT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.registeredAt = registeredAt != null ? registeredAt : LocalDateTime.now();
        this.idempotencyKey = idempotencyKey;
    }

    public void cancel() {
        if (this.status == RegistrationStatus.CANCELLED) {
            throw new IllegalStateException("Регистрация уже отменена");
        }
        this.status = RegistrationStatus.CANCELLED;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEventId() { return eventId; }
    public String getStudentName() { return studentName; }
    public String getStudentEmail() { return studentEmail; }
    public RegistrationStatus getStatus() { return status; }
    public void setStatus(RegistrationStatus status) { this.status = status; }
    public String getTicketNumber() { return ticketNumber; }
    public LocalDateTime getRegisteredAt() { return registeredAt; }
    public String getIdempotencyKey() { return idempotencyKey; }
}
