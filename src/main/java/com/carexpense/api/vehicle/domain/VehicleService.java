package com.carexpense.api.vehicle.domain;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class VehicleService {
    private final VehicleRepository vehicleRepository;

    public VehicleService(VehicleRepository vehicleRepository) {
        this.vehicleRepository = vehicleRepository;
    }

    @Transactional
    public Vehicle create(UUID ownerId, String make, String model, int productionYear, String licensePlate,
                          FuelType fuelType, String currency, int initialOdometerKm) {
        return vehicleRepository.save(new Vehicle(ownerId, make, model, productionYear, licensePlate,
                fuelType, currency, initialOdometerKm));
    }

    @Transactional(readOnly = true)
    public List<Vehicle> list(UUID ownerId) {
        return vehicleRepository.findAllByOwnerId(ownerId);
    }

    @Transactional(readOnly = true)
    public Vehicle findById(UUID ownerId, UUID vehicleId) {
        return vehicleRepository.findByIdAndOwnerId(vehicleId, ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehicle not found"));
    }

    @Transactional
    public Vehicle update(UUID ownerId, UUID vehicleId, String make, String model, int productionYear,
                          String licensePlate, FuelType fuelType, String currency, int initialOdometerKm) {
        var vehicle = findById(ownerId, vehicleId);
        vehicle.update(make, model, productionYear, licensePlate, fuelType, currency, initialOdometerKm);
        return vehicleRepository.saveAndFlush(vehicle);
    }

    @Transactional
    public void delete(UUID ownerId, UUID vehicleId) {
        vehicleRepository.delete(findById(ownerId, vehicleId));
    }
}