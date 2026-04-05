package com.c4twilight.clinic.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "waitlist_entries",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_waitlist_doc_patient_slot",
                columnNames = {"doctor_id", "patient_id", "slot_start_time", "status"}
        )
)
public class WaitlistEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doctor_id", nullable = false)
    private Doctor doctor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @Column(name = "slot_start_time", nullable = false)
    private LocalDateTime slotStartTime;

    @Column(nullable = false)
    private long position;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private WaitlistStatus status;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected WaitlistEntry() {
    }

    public WaitlistEntry(
            Doctor doctor,
            Patient patient,
            LocalDateTime slotStartTime,
            long position,
            WaitlistStatus status,
            LocalDateTime createdAt
    ) {
        this.doctor = doctor;
        this.patient = patient;
        this.slotStartTime = slotStartTime;
        this.position = position;
        this.status = status;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Doctor getDoctor() {
        return doctor;
    }

    public Patient getPatient() {
        return patient;
    }

    public LocalDateTime getSlotStartTime() {
        return slotStartTime;
    }

    public long getPosition() {
        return position;
    }

    public WaitlistStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setStatus(WaitlistStatus status) {
        this.status = status;
    }
}
