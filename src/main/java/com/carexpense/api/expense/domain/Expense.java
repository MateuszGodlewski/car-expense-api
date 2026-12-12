package com.carexpense.api.expense.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "expenses")
public class Expense {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "vehicle_id", nullable = false, updatable = false)
    private UUID vehicleId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ExpenseCategory category;
    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;
    @Column(name = "odometer_km")
    private Integer odometerKm;
    @Column(nullable = false, length = 150)
    private String title;
    @Column(columnDefinition = "text")
    private String notes;
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
    @OneToOne(mappedBy = "expense", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private MaintenanceEntry maintenance;

    protected Expense() {}

    public Expense(UUID vehicleId, ExpenseCategory category, LocalDate expenseDate, BigDecimal amount,
                   Integer odometerKm, String title, String notes) {
        this.vehicleId = vehicleId;
        this.category = category;
        this.expenseDate = expenseDate;
        this.amount = amount;
        this.odometerKm = odometerKm;
        this.title = title;
        this.notes = notes;
    }

    public void addMaintenance(String workshopName, String replacedParts, LocalDate warrantyUntil) {
        this.maintenance = new MaintenanceEntry(this, workshopName, replacedParts, warrantyUntil);
    }

    public void update(ExpenseCategory category, LocalDate date, BigDecimal amount, Integer odometerKm,
                       String title, String notes, ExpenseService.MaintenanceDetails details) {
        this.category = category;
        this.expenseDate = date;
        this.amount = amount;
        this.odometerKm = odometerKm;
        this.title = title;
        this.notes = notes;
        if (details == null) {
            this.maintenance = null;
        } else if (maintenance == null) {
            addMaintenance(details.workshopName(), details.replacedParts(), details.warrantyUntil());
        } else {
            maintenance.update(details.workshopName(), details.replacedParts(), details.warrantyUntil());
        }
    }

    public UUID getId() { return id; }
    public UUID getVehicleId() { return vehicleId; }
    public ExpenseCategory getCategory() { return category; }
    public LocalDate getExpenseDate() { return expenseDate; }
    public BigDecimal getAmount() { return amount; }
    public Integer getOdometerKm() { return odometerKm; }
    public String getTitle() { return title; }
    public String getNotes() { return notes; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public MaintenanceEntry getMaintenance() { return maintenance; }
}