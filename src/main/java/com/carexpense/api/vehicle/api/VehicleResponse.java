package com.carexpense.api.vehicle.api;

import com.carexpense.api.vehicle.domain.FuelType;
import com.carexpense.api.vehicle.domain.Vehicle;

import java.time.Instant;
import java.util.UUID;

public record VehicleResponse(UUID id, String make, String model, int productionYear, String licensePlate,
                              FuelType fuelType, String currency, int initialOdometerKm,
                              Instant createdAt, Instant updatedAt) {
    public static VehicleResponse from(Vehicle vehicle) {
        return new VehicleResponse(vehicle.getId(), vehicle.getMake(), vehicle.getModel(), vehicle.getProductionYear(),
                vehicle.getLicensePlate(), vehicle.getFuelType(), vehicle.getCurrency(), vehicle.getInitialOdometerKm(),
                vehicle.getCreatedAt(), vehicle.getUpdatedAt());
    }
}