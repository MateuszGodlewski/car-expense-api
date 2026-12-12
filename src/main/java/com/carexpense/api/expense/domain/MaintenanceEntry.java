package com.carexpense.api.expense.domain;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "maintenance_entries")
public class MaintenanceEntry {
    @Id
    @Column(name = "expense_id")
    private UUID id;
    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "expense_id")
    private Expense expense;
    @Column(name = "workshop_name", length = 150)
    private String workshopName;
    @Column(name = "replaced_parts", columnDefinition = "text")
    private String replacedParts;
    @Column(name = "warranty_until")
    private LocalDate warrantyUntil;

    protected MaintenanceEntry() {}

    public MaintenanceEntry(Expense expense, String workshopName, String replacedParts, LocalDate warrantyUntil) {
        this.expense = expense;
        this.workshopName = workshopName;
        this.replacedParts = replacedParts;
        this.warrantyUntil = warrantyUntil;
    }

    public void update(String workshopName, String replacedParts, LocalDate warrantyUntil) {
        this.workshopName = workshopName;
        this.replacedParts = replacedParts;
        this.warrantyUntil = warrantyUntil;
    }

    public String getWorkshopName() { return workshopName; }
    public String getReplacedParts() { return replacedParts; }
    public LocalDate getWarrantyUntil() { return warrantyUntil; }
}