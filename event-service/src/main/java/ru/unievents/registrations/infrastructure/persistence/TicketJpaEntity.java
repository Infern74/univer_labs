package ru.unievents.registrations.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "tickets")
public class TicketJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "registration_id", nullable = false)
    private Long registrationId;

    @Column(name = "ticket_type_id")
    private Long ticketTypeId;

    @Column(name = "ticket_code", nullable = false, unique = true, length = 64)
    private String ticketCode;

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";

    @Column(name = "qr_payload", length = 1000)
    private String qrPayload;

    @Column(name = "issued_at")
    private LocalDateTime issuedAt = LocalDateTime.now();

    public TicketJpaEntity() {}

    public TicketJpaEntity(Long id, Long registrationId, Long ticketTypeId, String ticketCode, String status, String qrPayload) {
        this.id = id;
        this.registrationId = registrationId;
        this.ticketTypeId = ticketTypeId;
        this.ticketCode = ticketCode;
        this.status = status;
        this.qrPayload = qrPayload;
        this.issuedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRegistrationId() { return registrationId; }
    public void setRegistrationId(Long registrationId) { this.registrationId = registrationId; }

    public Long getTicketTypeId() { return ticketTypeId; }
    public void setTicketTypeId(Long ticketTypeId) { this.ticketTypeId = ticketTypeId; }

    public String getTicketCode() { return ticketCode; }
    public void setTicketCode(String ticketCode) { this.ticketCode = ticketCode; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getQrPayload() { return qrPayload; }
    public void setQrPayload(String qrPayload) { this.qrPayload = qrPayload; }

    public LocalDateTime getIssuedAt() { return issuedAt; }
    public void setIssuedAt(LocalDateTime issuedAt) { this.issuedAt = issuedAt; }
}
