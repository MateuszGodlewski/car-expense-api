package com.carexpense.api.fuel.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record FuelHistoryItem(UUID expenseId, LocalDate date, BigDecimal amount, Integer odometerKm,
        BigDecimal liters, BigDecimal pricePerLiter, boolean fullTank, String stationName,
        BigDecimal consumptionPer100Km, BigDecimal costPer100Km) {
}