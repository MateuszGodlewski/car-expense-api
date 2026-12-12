package com.carexpense.api.expense.domain;

import com.carexpense.api.vehicle.domain.VehicleService;
import com.carexpense.api.expense.FuelExpenseDeleted;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class ExpenseService {
    private final ExpenseRepository repository;
    private final VehicleService vehicles;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    public ExpenseService(ExpenseRepository repository, VehicleService vehicles, Clock clock, ApplicationEventPublisher events) {
        this.repository = repository;
        this.vehicles = vehicles;
        this.clock = clock;
        this.events = events;
    }

    public void verifyVehicleOwnership(UUID vehicleId, UUID ownerId) {
        vehicles.findById(ownerId, vehicleId);
    }

    @Transactional
    public Expense create(UUID vehicleId, UUID ownerId, ExpenseCategory category, LocalDate date, BigDecimal amount,
                          Integer odometerKm, String title, String notes, MaintenanceDetails maintenance) {
        verifyVehicleOwnership(vehicleId, ownerId);
        validate(category, date, amount, odometerKm, title, maintenance);
        var expense = new Expense(vehicleId, category, date, amount, odometerKm, title, notes);
        if (maintenance != null) {
            expense.addMaintenance(maintenance.workshopName(), maintenance.replacedParts(), maintenance.warrantyUntil());
        }
        return repository.save(expense);
    }

    private void validate(ExpenseCategory category, LocalDate date, BigDecimal amount, Integer odometerKm,
                          String title, MaintenanceDetails maintenance) {
        if (category == null || date == null || date.isAfter(LocalDate.now(clock)) || amount == null
                || amount.signum() <= 0 || amount.stripTrailingZeros().scale() > 2
                || amount.compareTo(new BigDecimal("99999999.99")) > 0
                || (odometerKm != null && odometerKm < 0) || title == null || title.isBlank() || title.length() > 150
                || (maintenance != null && category != ExpenseCategory.MAINTENANCE && category != ExpenseCategory.INSPECTION)
                || (maintenance != null && maintenance.workshopName() != null && maintenance.workshopName().length() > 150)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid expense data");
        }
    }

    private Expense findOwned(UUID ownerId, UUID expenseId) {
        var expense = repository.findById(expenseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Expense not found"));
        verifyVehicleOwnership(expense.getVehicleId(), ownerId);
        return expense;
    }

    @Transactional(readOnly = true)
    public Expense findFuel(UUID ownerId, UUID expenseId) {
        var expense = findOwned(ownerId, expenseId);
        if (expense.getCategory() != ExpenseCategory.FUEL) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Fuel entry not found");
        }
        return expense;
    }

    @Transactional
    public void updateFuel(UUID vehicleId, UUID ownerId, UUID expenseId, LocalDate date, BigDecimal amount,
                           Integer odometerKm, String title, String notes) {
        var expense = findFuel(ownerId, expenseId);
        if (!expense.getVehicleId().equals(vehicleId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Fuel entry not found");
        }
        validate(ExpenseCategory.FUEL, date, amount, odometerKm, title, null);
        expense.update(ExpenseCategory.FUEL, date, amount, odometerKm, title, notes, null);
    }

    @Transactional
    public void deleteFuel(UUID vehicleId, UUID ownerId, UUID expenseId) {
        var expense = findFuel(ownerId, expenseId);
        if (!expense.getVehicleId().equals(vehicleId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Fuel entry not found");
        }
        delete(ownerId, expenseId);
    }

    @Transactional
    public Expense update(UUID ownerId, UUID expenseId, ExpenseCategory category, LocalDate date, BigDecimal amount,
                          Integer odometerKm, String title, String notes, MaintenanceDetails maintenance) {
        var expense = findOwned(ownerId, expenseId);
        if (category == ExpenseCategory.FUEL || expense.getCategory() == ExpenseCategory.FUEL) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fuel expenses must be updated through the fuel endpoint");
        }
        validate(category, date, amount, odometerKm, title, maintenance);
        expense.update(category, date, amount, odometerKm, title, notes, maintenance);
        return repository.saveAndFlush(expense);
    }

    @Transactional
    public void delete(UUID ownerId, UUID expenseId) {
        var expense = findOwned(ownerId, expenseId);
        var fuel = expense.getCategory() == ExpenseCategory.FUEL;
        var vehicleId = expense.getVehicleId();
        repository.delete(expense);
        repository.flush();
        if (fuel) events.publishEvent(new FuelExpenseDeleted(vehicleId, ownerId));
    }

    @Transactional(readOnly = true)
    public Page<Expense> list(UUID vehicleId, UUID ownerId, Pageable pageable) {
        verifyVehicleOwnership(vehicleId, ownerId);
        return repository.findAllByVehicleId(vehicleId, pageable);
    }

    @Transactional(readOnly = true)
    public Expense find(UUID vehicleId, UUID ownerId, UUID expenseId) {
        verifyVehicleOwnership(vehicleId, ownerId);
        return repository.findByIdAndVehicleId(expenseId, vehicleId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Expense not found"));
    }

    @Transactional(readOnly = true)
    public List<Expense> listFuel(UUID vehicleId, UUID ownerId) {
        verifyVehicleOwnership(vehicleId, ownerId);
        return repository.findAllByVehicleIdAndCategoryOrderByExpenseDateAscCreatedAtAscIdAsc(vehicleId, ExpenseCategory.FUEL);
    }

    public record MaintenanceDetails(String workshopName, String replacedParts, LocalDate warrantyUntil) {}
}