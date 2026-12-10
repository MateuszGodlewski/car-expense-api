package com.carexpense.api.reminder.api;

import com.carexpense.api.reminder.domain.ReminderType;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateReminderRequest(
        @NotBlank @Size(max = 150) String title,
        @NotNull ReminderType type,
        LocalDate dueDate,
        @PositiveOrZero Integer dueOdometerKm,
        String notes) {
    @AssertTrue(message = "At least one of dueDate or dueOdometerKm is required")
    @JsonIgnore
    public boolean isTargetPresent() {
        return dueDate != null || dueOdometerKm != null;
    }
}