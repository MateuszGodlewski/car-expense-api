package com.carexpense.api.expense.api;

import com.carexpense.api.expense.domain.Expense;
import com.carexpense.api.expense.domain.ExpenseCategory;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record ExpenseResponse(UUID id, UUID vehicleId, ExpenseCategory category, LocalDate expenseDate,
                              BigDecimal amount, Integer odometerKm, String title, String notes,
                              Instant createdAt, Instant updatedAt, MaintenanceResponse maintenance) {
    public static ExpenseResponse from(Expense expense) {
        var entry = expense.getMaintenance();
        var maintenance = entry == null ? null : new MaintenanceResponse(entry.getWorkshopName(),
                entry.getReplacedParts(), entry.getWarrantyUntil());
        return new ExpenseResponse(expense.getId(), expense.getVehicleId(), expense.getCategory(), expense.getExpenseDate(),
                expense.getAmount(), expense.getOdometerKm(), expense.getTitle(), expense.getNotes(),
                expense.getCreatedAt(), expense.getUpdatedAt(), maintenance);
    }

    public record MaintenanceResponse(String workshopName, String replacedParts, LocalDate warrantyUntil) {}
}