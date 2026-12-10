package com.carexpense.api.reminder.api;

import com.carexpense.api.reminder.domain.ReminderService.ReminderDetails;
import com.carexpense.api.reminder.domain.ReminderStatus;
import com.carexpense.api.reminder.domain.ReminderType;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record ReminderResponse(UUID id, UUID vehicleId, String title, ReminderType type, LocalDate dueDate,
                               Integer dueOdometerKm, boolean completed, String notes, Instant createdAt,
                               Instant updatedAt, ReminderStatus status) {
    public static ReminderResponse from(ReminderDetails details) {
        var reminder = details.reminder();
        return new ReminderResponse(reminder.getId(), reminder.getVehicleId(), reminder.getTitle(), reminder.getType(),
                reminder.getDueDate(), reminder.getDueOdometerKm(), reminder.isCompleted(), reminder.getNotes(),
                reminder.getCreatedAt(), reminder.getUpdatedAt(), details.status());
    }
}