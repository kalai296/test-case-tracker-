package com.healthcare.cpx.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "audit_event")
public class AuditEventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    @Column(name = "session_id")
    private String sessionId;

    @Column(name = "appointment_id")
    private String appointmentId;

    @Column
    private String detail;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public static AuditEventEntity of(String type, String sessionId, String appointmentId, String detail) {
        AuditEventEntity e = new AuditEventEntity();
        e.eventType = type;
        e.sessionId = sessionId;
        e.appointmentId = appointmentId;
        e.detail = detail;
        return e;
    }
}