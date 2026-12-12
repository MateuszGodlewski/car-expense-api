package com.carexpense.api.expense.api;

import com.carexpense.api.expense.domain.ExpenseCategory;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record UpdateExpenseRequest(
        @NotNull ExpenseCategory category,
        @NotNull @PastOrPresent LocalDate expenseDate,
        @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal amount,
        @PositiveOrZero Integer odometerKm,
        @NotBlank @Size(max = 150) String title,
        String notes,
        @Valid CreateExpenseRequest.MaintenanceRequest maintenance) {}