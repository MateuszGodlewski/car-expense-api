package com.carexpense.api.fuel.domain;

import com.carexpense.api.expense.ExpenseGateway;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class FuelService {
    private final ExpenseGateway expenseGateway;
    private final FuelEntryRepository repository;
    private final FuelHistoryCalculator calculator = new FuelHistoryCalculator();

    public FuelService(ExpenseGateway expenseGateway, FuelEntryRepository repository) {
        this.expenseGateway = expenseGateway;
        this.repository = repository;
    }

    @Transactional
    public UUID create(UUID vehicleId, UUID ownerId, LocalDate date, BigDecimal amount, Integer odometerKm,
            String title, String notes, BigDecimal liters, BigDecimal pricePerLiter, boolean fullTank, String stationName) {
        expenseGateway.verifyVehicleOwnership(vehicleId, ownerId);
        var id = expenseGateway.createFuelExpense(vehicleId, ownerId, date, amount, odometerKm, title, notes);
        repository.save(new FuelEntry(id, liters, pricePerLiter, fullTank, stationName));
        return id;
    }

    @Transactional
    public void update(UUID vehicleId, UUID ownerId, UUID expenseId, LocalDate date, BigDecimal amount,
            Integer odometerKm, String title, String notes, BigDecimal liters, BigDecimal pricePerLiter,
            boolean fullTank, String stationName) {
        expenseGateway.updateFuelExpense(vehicleId, ownerId, expenseId, date, amount, odometerKm, title, notes);
        var entry = repository.findById(expenseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fuel entry not found"));
        entry.update(liters, pricePerLiter, fullTank, stationName);
    }

    @Transactional
    public void delete(UUID vehicleId, UUID ownerId, UUID expenseId) {
        expenseGateway.deleteFuelExpense(vehicleId, ownerId, expenseId);
    }

    @Transactional
    public UpdatedFuelEntry update(UUID ownerId, UUID expenseId, LocalDate date, Integer odometerKm,
            BigDecimal liters, BigDecimal pricePerLiter, boolean fullTank, String stationName, String notes) {
        var expense = expenseGateway.findFuelExpense(ownerId, expenseId);
        var entry = repository.findById(expenseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fuel entry not found"));
        var amount = liters.multiply(pricePerLiter).setScale(2, RoundingMode.HALF_UP);
        if (amount.signum() <= 0 || amount.precision() > 10) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Calculated amount is out of range");
        }
        expenseGateway.updateFuelExpense(expense.vehicleId(), ownerId, expenseId, date, amount,
                odometerKm, expense.title(), notes);
        entry.update(liters, pricePerLiter, fullTank, stationName);
        return new UpdatedFuelEntry(expense.vehicleId(), amount);
    }

    @Transactional
    public void delete(UUID ownerId, UUID expenseId) {
        var expense = expenseGateway.findFuelExpense(ownerId, expenseId);
        expenseGateway.deleteFuelExpense(expense.vehicleId(), ownerId, expenseId);
    }

    public record UpdatedFuelEntry(UUID vehicleId, BigDecimal amount) {
    }

    @Transactional(readOnly = true)
    public List<FuelHistoryItem> history(UUID vehicleId, UUID ownerId) {
        expenseGateway.verifyVehicleOwnership(vehicleId, ownerId);
        var expenses = expenseGateway.listFuelExpenses(vehicleId, ownerId);
        var ids = expenses.stream().map(ExpenseGateway.FuelExpense::id).toList();
        var entries = repository.findAllById(ids).stream()
                .collect(Collectors.toMap(FuelEntry::getExpenseId, Function.identity()));
        return calculator.calculate(expenses, entries);
    }
}