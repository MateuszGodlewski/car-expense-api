package com.carexpense.api.fuel.domain;

import com.carexpense.api.expense.ExpenseGateway;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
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