package com.carexpense.api.expense.api;

import com.carexpense.api.expense.domain.ExpenseCategory;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateExpenseRequest(
        @NotNull ExpenseCategory category,
        @NotNull @PastOrPresent LocalDate expenseDate,
        @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal amount,
        @PositiveOrZero Integer odometerKm,
        @NotBlank @Size(max = 150) String title,
        String notes,
        @Valid MaintenanceRequest maintenance) {
    public record MaintenanceRequest(@Size(max = 150) String workshopName, String replacedParts, LocalDate warrantyUntil) {}
}