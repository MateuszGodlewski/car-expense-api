package com.carexpense.api.expense;

import com.carexpense.api.expense.domain.ExpenseCategory;
import com.carexpense.api.expense.domain.ExpenseService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class ExpenseGateway {
    private final ExpenseService expenses;

    public ExpenseGateway(ExpenseService expenses) {
        this.expenses = expenses;
    }

    @Transactional
    public UUID createFuelExpense(UUID vehicleId, UUID ownerId, LocalDate date, BigDecimal amount,
                                  Integer odometerKm, String title, String notes) {
        return expenses.create(vehicleId, ownerId, ExpenseCategory.FUEL, date, amount, odometerKm, title, notes, null).getId();
    }

    public void verifyVehicleOwnership(UUID vehicleId, UUID ownerId) {
        expenses.verifyVehicleOwnership(vehicleId, ownerId);
    }

    @Transactional(readOnly = true)
    public List<FuelExpense> listFuelExpenses(UUID vehicleId, UUID ownerId) {
        return expenses.listFuel(vehicleId, ownerId).stream()
                .map(e -> new FuelExpense(e.getId(), e.getExpenseDate(), e.getAmount(), e.getOdometerKm())).toList();
    }

    public record FuelExpense(UUID id, LocalDate expenseDate, BigDecimal amount, Integer odometerKm) {}
}