package com.carexpense.api.fuel.domain;

import com.carexpense.api.expense.ExpenseGateway.FuelExpense;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class FuelHistoryCalculator {
    public List<FuelHistoryItem> calculate(List<FuelExpense> expenses, Map<UUID, FuelEntry> entries) {
        var result = new ArrayList<FuelHistoryItem>();
        Integer previousFullOdometer = null;
        boolean hasPreviousFull = false;
        var liters = BigDecimal.ZERO;
        var cost = BigDecimal.ZERO;
        for (var expense : expenses) {
            var entry = entries.get(expense.id());
            if (entry == null) {
                throw new IllegalStateException("Missing fuel entry for expense " + expense.id());
            }
            if (hasPreviousFull) {
                liters = liters.add(entry.getLiters());
                cost = cost.add(expense.amount());
            }
            BigDecimal consumption = null;
            BigDecimal costPer100Km = null;
            if (entry.isFullTank()) {
                if (hasPreviousFull && previousFullOdometer != null && expense.odometerKm() != null) {
                    long distance = (long) expense.odometerKm() - previousFullOdometer;
                    if (distance > 0) {
                        consumption = per100Km(liters, distance);
                        costPer100Km = per100Km(cost, distance);
                    }
                }
                hasPreviousFull = true;
                previousFullOdometer = expense.odometerKm();
                liters = BigDecimal.ZERO;
                cost = BigDecimal.ZERO;
            }
            result.add(new FuelHistoryItem(expense.id(), expense.expenseDate(), expense.amount(), expense.odometerKm(),
                    entry.getLiters(), entry.getPricePerLiter(), entry.isFullTank(), entry.getStationName(),
                    consumption, costPer100Km));
        }
        return result;
    }

    private BigDecimal per100Km(BigDecimal value, long distance) {
        return value.multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(distance), 2, RoundingMode.HALF_UP);
    }
}