package com.carexpense.api.fuel.api;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record UpdateFuelEntryRequest(@NotNull @PastOrPresent LocalDate expenseDate,
        @PositiveOrZero Integer odometerKm,
        @NotNull @Positive @Digits(integer = 5, fraction = 3) BigDecimal liters,
        @NotNull @Positive @Digits(integer = 5, fraction = 3) BigDecimal pricePerLiter,
        @NotNull Boolean isFullTank, @Size(max = 100) String stationName, String notes) {
}