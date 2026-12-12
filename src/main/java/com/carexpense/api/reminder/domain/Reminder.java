package com.carexpense.api.reminder.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "reminders")
public class Reminder {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "vehicle_id", nullable = false, updatable = false)
    private UUID vehicleId;
    @Column(nullable = false, length = 150)
    private String title;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ReminderType type;
    @Column(name = "due_date")
    private LocalDate dueDate;
    @Column(name = "due_odometer_km")
    private Integer dueOdometerKm;
    @Column(name = "is_completed", nullable = false)
    private boolean completed;
    @Column(columnDefinition = "text")
    private String notes;
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Reminder() {}

    public Reminder(UUID vehicleId, String title, ReminderType type, LocalDate dueDate, Integer dueOdometerKm, String notes) {
        this.vehicleId = vehicleId;
        update(title, type, dueDate, dueOdometerKm, notes);
    }

    public void update(String title, ReminderType type, LocalDate dueDate, Integer dueOdometerKm, String notes) {
        this.title = title;
        this.type = type;
        this.dueDate = dueDate;
        this.dueOdometerKm = dueOdometerKm;
        this.notes = notes;
    }

    public void complete() { completed = true; }
    public UUID getId() { return id; }
    public UUID getVehicleId() { return vehicleId; }
    public String getTitle() { return title; }
    public ReminderType getType() { return type; }
    public LocalDate getDueDate() { return dueDate; }
    public Integer getDueOdometerKm() { return dueOdometerKm; }
    public boolean isCompleted() { return completed; }
    public String getNotes() { return notes; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}