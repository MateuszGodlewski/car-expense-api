package com.carexpense.api.reminder.domain;

import com.carexpense.api.expense.domain.ExpenseRepository;
import com.carexpense.api.vehicle.domain.Vehicle;
import com.carexpense.api.vehicle.domain.VehicleService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class ReminderService {
    private final ReminderRepository reminders;
    private final VehicleService vehicles;
    private final ExpenseRepository expenses;
    private final Clock clock;

    public ReminderService(ReminderRepository reminders, VehicleService vehicles, ExpenseRepository expenses, Clock clock) {
        this.reminders = reminders;
        this.vehicles = vehicles;
        this.expenses = expenses;
        this.clock = clock;
    }

    @Transactional
    public ReminderDetails create(UUID vehicleId, UUID ownerId, String title, ReminderType type,
                                  LocalDate dueDate, Integer dueOdometerKm, String notes) {
        var vehicle = vehicles.findById(ownerId, vehicleId);
        validate(title, type, dueDate, dueOdometerKm);
        var reminder = reminders.save(new Reminder(vehicleId, title, type, dueDate, dueOdometerKm, notes));
        return details(reminder, currentOdometer(vehicle), LocalDate.now(clock));
    }

    private void validate(String title, ReminderType type, LocalDate dueDate, Integer dueOdometerKm) {
        if (title == null || title.isBlank() || title.length() > 150 || type == null
                || (dueDate == null && dueOdometerKm == null) || (dueOdometerKm != null && dueOdometerKm < 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid reminder data");
        }
    }

    @Transactional(readOnly = true)
    public List<ReminderDetails> list(UUID vehicleId, UUID ownerId) {
        var vehicle = vehicles.findById(ownerId, vehicleId);
        int odometer = currentOdometer(vehicle);
        var today = LocalDate.now(clock);
        return reminders.findAllByVehicleIdOrderByCreatedAtDescIdDesc(vehicleId).stream()
                .map(reminder -> details(reminder, odometer, today)).toList();
    }

    @Transactional(readOnly = true)
    public ReminderDetails find(UUID id, UUID ownerId) {
        var reminder = findOwned(id, ownerId);
        var vehicle = vehicles.findById(ownerId, reminder.getVehicleId());
        return details(reminder, currentOdometer(vehicle), LocalDate.now(clock));
    }

    @Transactional
    public ReminderDetails update(UUID id, UUID ownerId, String title, ReminderType type,
                                  LocalDate dueDate, Integer dueOdometerKm, String notes) {
        var reminder = findOwned(id, ownerId);
        validate(title, type, dueDate, dueOdometerKm);
        reminder.update(title, type, dueDate, dueOdometerKm, notes);
        reminders.saveAndFlush(reminder);
        var vehicle = vehicles.findById(ownerId, reminder.getVehicleId());
        return details(reminder, currentOdometer(vehicle), LocalDate.now(clock));
    }

    @Transactional
    public ReminderDetails complete(UUID id, UUID ownerId) {
        var reminder = findOwned(id, ownerId);
        reminder.complete();
        reminders.saveAndFlush(reminder);
        return details(reminder, 0, LocalDate.now(clock));
    }

    @Transactional
    public void delete(UUID id, UUID ownerId) {
        reminders.delete(findOwned(id, ownerId));
    }

    private Reminder findOwned(UUID id, UUID ownerId) {
        var reminder = reminders.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reminder not found"));
        vehicles.findById(ownerId, reminder.getVehicleId());
        return reminder;
    }

    private int currentOdometer(Vehicle vehicle) {
        var recorded = expenses.findMaxOdometerKmByVehicleId(vehicle.getId());
        return recorded == null ? vehicle.getInitialOdometerKm() : Math.max(vehicle.getInitialOdometerKm(), recorded);
    }

    public static ReminderDetails details(Reminder reminder, int odometer, LocalDate today) {
        var status = reminder.isCompleted() ? ReminderStatus.COMPLETED
                : ((reminder.getDueDate() != null && reminder.getDueDate().isBefore(today))
                || (reminder.getDueOdometerKm() != null && reminder.getDueOdometerKm() < odometer))
                ? ReminderStatus.OVERDUE : ReminderStatus.UPCOMING;
        return new ReminderDetails(reminder, status);
    }

    public record ReminderDetails(Reminder reminder, ReminderStatus status) {}
}