package com.carexpense.api.fuel.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record FuelEntryResponse(UUID id, UUID vehicleId, LocalDate expenseDate, BigDecimal amount,
        Integer odometerKm, BigDecimal liters, BigDecimal pricePerLiter, boolean isFullTank,
        String stationName, String notes) {
}