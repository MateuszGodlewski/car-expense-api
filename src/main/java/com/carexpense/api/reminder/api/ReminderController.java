package com.carexpense.api.reminder.api;

import com.carexpense.api.common.CurrentUserProvider;
import com.carexpense.api.reminder.domain.ReminderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(value = "/api/v1", produces = MediaType.APPLICATION_JSON_VALUE)
public class ReminderController {
    private final ReminderService reminders;
    private final CurrentUserProvider currentUser;

    public ReminderController(ReminderService reminders, CurrentUserProvider currentUser) {
        this.reminders = reminders;
        this.currentUser = currentUser;
    }

    @PostMapping("/vehicles/{vehicleId}/reminders")
    @Operation(summary = "Create a reminder")
    public ResponseEntity<ReminderResponse> create(@PathVariable UUID vehicleId, @Valid @RequestBody CreateReminderRequest request) {
        var result = reminders.create(vehicleId, currentUser.getCurrentUserId(), request.title(), request.type(),
                request.dueDate(), request.dueOdometerKm(), request.notes());
        var location = ServletUriComponentsBuilder.fromCurrentContextPath().path("/api/v1/reminders/{id}")
                .buildAndExpand(result.reminder().getId()).toUri();
        return ResponseEntity.created(location).body(ReminderResponse.from(result));
    }

    @GetMapping("/vehicles/{vehicleId}/reminders")
    @Operation(summary = "List a vehicle's reminders")
    public ResponseEntity<List<ReminderResponse>> list(@PathVariable UUID vehicleId) {
        return ResponseEntity.ok(reminders.list(vehicleId, currentUser.getCurrentUserId()).stream()
                .map(ReminderResponse::from).toList());
    }

    @GetMapping("/reminders/{id}")
    @Operation(summary = "Get a reminder")
    public ResponseEntity<ReminderResponse> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ReminderResponse.from(reminders.find(id, currentUser.getCurrentUserId())));
    }

    @PutMapping(value = "/reminders/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Update a reminder")
    @ApiResponse(responseCode = "200", description = "Reminder updated")
    @ApiResponse(responseCode = "400", description = "Invalid reminder data")
    @ApiResponse(responseCode = "404", description = "Reminder not found")
    public ResponseEntity<ReminderResponse> update(@PathVariable UUID id, @Valid @RequestBody UpdateReminderRequest request) {
        return ResponseEntity.ok(ReminderResponse.from(reminders.update(id, currentUser.getCurrentUserId(),
                request.title(), request.type(), request.dueDate(), request.dueOdometerKm(), request.notes())));
    }

    @PatchMapping("/reminders/{id}/complete")
    @Operation(summary = "Complete a reminder")
    public ResponseEntity<ReminderResponse> complete(@PathVariable UUID id) {
        return ResponseEntity.ok(ReminderResponse.from(reminders.complete(id, currentUser.getCurrentUserId())));
    }

    @DeleteMapping("/reminders/{id}")
    @Operation(summary = "Delete a reminder")
    @ApiResponse(responseCode = "204", description = "Reminder deleted")
    @ApiResponse(responseCode = "404", description = "Reminder not found")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        reminders.delete(id, currentUser.getCurrentUserId());
        return ResponseEntity.noContent().build();
    }
}