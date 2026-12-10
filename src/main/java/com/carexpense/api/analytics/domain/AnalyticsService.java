package com.carexpense.api.analytics.domain;

import com.carexpense.api.expense.domain.Expense;
import com.carexpense.api.expense.domain.ExpenseCategory;
import com.carexpense.api.expense.domain.ExpenseRepository;
import com.carexpense.api.fuel.domain.FuelHistoryItem;
import com.carexpense.api.fuel.domain.FuelService;
import com.carexpense.api.vehicle.domain.VehicleService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.UUID;

@Service
public class AnalyticsService {
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private final VehicleService vehicles;
    private final ExpenseRepository expenses;
    private final FuelService fuel;
    private final Clock clock;

    public AnalyticsService(VehicleService vehicles, ExpenseRepository expenses, FuelService fuel, Clock clock) {
        this.vehicles = vehicles;
        this.expenses = expenses;
        this.fuel = fuel;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Summary summary(UUID vehicleId, UUID ownerId) {
        var vehicle = vehicles.findById(ownerId, vehicleId);
        var all = expenses.findAllByVehicleId(vehicleId);
        var total = all.stream().map(Expense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        var categories = new EnumMap<ExpenseCategory, BigDecimal>(ExpenseCategory.class);
        all.forEach(e -> categories.merge(e.getCategory(), e.getAmount(), BigDecimal::add));
        var breakdown = categories.entrySet().stream()
                .map(e -> new CategoryCost(e.getKey(), e.getValue(),
                        total.signum() == 0 ? BigDecimal.ZERO : divide(e.getValue().multiply(HUNDRED), total)))
                .toList();
        var maxOdometer = all.stream().map(Expense::getOdometerKm).filter(java.util.Objects::nonNull)
                .mapToInt(Integer::intValue).max();
        long distance = maxOdometer.isPresent() ? (long) maxOdometer.getAsInt() - vehicle.getInitialOdometerKm() : 0;
        var history = fuel.history(vehicleId, ownerId);
        var liters = BigDecimal.ZERO;
        var priceSum = BigDecimal.ZERO;
        for (var item : history) {
            liters = liters.add(item.liters());
            priceSum = priceSum.add(item.pricePerLiter().multiply(item.liters()));
        }
        return new Summary(total, breakdown,
                distance > 0 ? divide(total, BigDecimal.valueOf(distance)) : null,
                distance > 0 ? divide(total.multiply(HUNDRED), BigDecimal.valueOf(distance)) : null,
                consumption(history), liters.signum() > 0 ? divide(priceSum, liters) : null);
    }

    @Transactional(readOnly = true)
    public List<MonthlyCost> monthly(UUID vehicleId, UUID ownerId) {
        vehicles.findById(ownerId, vehicleId);
        var current = YearMonth.now(clock);
        var totals = new java.util.HashMap<YearMonth, BigDecimal>();
        for (var expense : expenses.findAllByVehicleId(vehicleId)) {
            var month = YearMonth.from(expense.getExpenseDate());
            totals.merge(month, expense.getAmount(), BigDecimal::add);
        }
        var result = new ArrayList<MonthlyCost>();
        for (int i = 11; i >= 0; i--) {
            var month = current.minusMonths(i);
            result.add(new MonthlyCost(month.toString(), totals.getOrDefault(month, BigDecimal.ZERO)));
        }
        return result;
    }

    private BigDecimal consumption(List<FuelHistoryItem> history) {
        Integer previous = null;
        boolean hasPrevious = false;
        var intervalLiters = BigDecimal.ZERO;
        var validLiters = BigDecimal.ZERO;
        long validDistance = 0;
        for (var item : history) {
            if (hasPrevious) intervalLiters = intervalLiters.add(item.liters());
            if (item.fullTank()) {
                if (hasPrevious && previous != null && item.odometerKm() != null) {
                    long distance = (long) item.odometerKm() - previous;
                    if (distance > 0) {
                        validDistance += distance;
                        validLiters = validLiters.add(intervalLiters);
                    }
                }
                hasPrevious = true;
                previous = item.odometerKm();
                intervalLiters = BigDecimal.ZERO;
            }
        }
        return validDistance > 0 ? divide(validLiters.multiply(HUNDRED), BigDecimal.valueOf(validDistance)) : null;
    }

    private BigDecimal divide(BigDecimal numerator, BigDecimal denominator) {
        return numerator.divide(denominator, 2, RoundingMode.HALF_UP);
    }

    public record CategoryCost(ExpenseCategory category, BigDecimal amount, BigDecimal percentage) {}
    public record Summary(BigDecimal totalCost, List<CategoryCost> categories, BigDecimal costPerKm,
                          BigDecimal costPer100Km, BigDecimal averageConsumptionPer100Km,
                          BigDecimal averagePricePerLiter) {}
    public record MonthlyCost(String month, BigDecimal amount) {}
}