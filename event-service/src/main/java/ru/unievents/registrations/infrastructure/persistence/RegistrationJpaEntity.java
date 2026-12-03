package ru.unievents.registrations.infrastructure.persistence;

import jakarta.persistence.*;
import ru.unievents.registrations.domain.model.RegistrationStatus;

import java.time.LocalDateTime;

@Entity
@Table(name = "registrations", indexes = {
    @Index(name = "idx_reg_event_email", columnList = "eventId,studentEmail"),
    @Index(name = "idx_reg_idempotency", columnList = "idempotencyKey")
})
public class RegistrationJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long eventId;

    @Column(nullable = false)
    private String studentName;

    @Column(nullable = false)
    private String studentEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RegistrationStatus status;

    @Column(nullable = false, unique = true)
    private String ticketNumber;

    @Column(nullable = false)
    private LocalDateTime registeredAt;

    @Column(name = "idempotency_key", length = 128)
    private String idempotencyKey;

    public RegistrationJpaEntity() {}

    public RegistrationJpaEntity(Long id, Long eventId, String studentName, String studentEmail, RegistrationStatus status, String ticketNumber, LocalDateTime registeredAt, String idempotencyKey) {
        this.id = id;
        this.eventId = eventId;
        this.studentName = studentName;
        this.studentEmail = studentEmail;
        this.status = status;
        this.ticketNumber = ticketNumber;
        this.registeredAt = registeredAt;
        this.idempotencyKey = idempotencyKey;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEventId() { return eventId; }
    public void setEventId(Long eventId) { this.eventId = eventId; }

    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }

    public String getStudentEmail() { return studentEmail; }
    public void setStudentEmail(String studentEmail) { this.studentEmail = studentEmail; }

    public RegistrationStatus getStatus() { return status; }
    public void setStatus(RegistrationStatus status) { this.status = status; }

    public String getTicketNumber() { return ticketNumber; }
    public void setTicketNumber(String ticketNumber) { this.ticketNumber = ticketNumber; }

    public LocalDateTime getRegisteredAt() { return registeredAt; }
    public void setRegisteredAt(LocalDateTime registeredAt) { this.registeredAt = registeredAt; }

    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
}
