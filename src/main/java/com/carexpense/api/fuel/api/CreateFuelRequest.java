package com.carexpense.api.fuel.api;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateFuelRequest(@NotNull @PastOrPresent LocalDate date,
        @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal amount,
        @PositiveOrZero Integer odometerKm, @NotBlank @Size(max = 150) String title, String notes,
        @NotNull @Positive @Digits(integer = 5, fraction = 3) BigDecimal liters,
        @NotNull @Positive @Digits(integer = 5, fraction = 3) BigDecimal pricePerLiter,
        @NotNull Boolean fullTank, @Size(max = 100) String stationName) {
}