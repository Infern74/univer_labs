package ru.unievents.registrations.domain.model;

import java.time.LocalDateTime;
import java.util.Objects;

public class Registration {
    private Long id;
    private Long eventId;
    private Participant participant;
    private RegistrationStatus status;
    private TicketCode ticketCode;
    private LocalDateTime registeredAt;
    private String idempotencyKey;

    public Registration(Long id, Long eventId, String studentName, String studentEmail, RegistrationStatus status, String ticketNumber, LocalDateTime registeredAt, String idempotencyKey) {
        this.id = id;
        this.eventId = Objects.requireNonNull(eventId, "ID мероприятия обязателен");
        Objects.requireNonNull(studentName, "Имя студента обязательно");
        Objects.requireNonNull(studentEmail, "Email студента обязателен");
        this.participant = Participant.of(studentName, studentEmail);
        this.status = status != null ? status : RegistrationStatus.CONFIRMED;
        this.ticketCode = ticketNumber != null ? new TicketCode(ticketNumber) : TicketCode.generate();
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
    public Participant getParticipant() { return participant; }
    public String getStudentName() { return participant.fullName(); }
    public String getStudentEmail() { return participant.email().value(); }
    public RegistrationStatus getStatus() { return status; }
    public void setStatus(RegistrationStatus status) { this.status = status; }
    public TicketCode getTicketCode() { return ticketCode; }
    public String getTicketNumber() { return ticketCode.value(); }
    public LocalDateTime getRegisteredAt() { return registeredAt; }
    public String getIdempotencyKey() { return idempotencyKey; }
}
