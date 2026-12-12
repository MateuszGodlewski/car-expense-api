package com.carexpense.api.vehicle.api;

import com.carexpense.api.vehicle.domain.FuelType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record UpdateVehicleRequest(
        @NotBlank @Size(max = 100) String make,
        @NotBlank @Size(max = 100) String model,
        @NotNull @Min(1900) @Max(2100) Integer productionYear,
        @Size(max = 20) String licensePlate,
        @NotNull FuelType fuelType,
        @NotBlank @Size(min = 3, max = 3) String currency,
        @NotNull @PositiveOrZero Integer initialOdometerKm) {
}