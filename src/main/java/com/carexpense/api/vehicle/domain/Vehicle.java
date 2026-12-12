package com.carexpense.api.vehicle.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "vehicles")
public class Vehicle {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(nullable = false, length = 100)
    private String make;

    @Column(nullable = false, length = 100)
    private String model;

    @Column(name = "production_year", nullable = false)
    private int productionYear;

    @Column(name = "license_plate", length = 20)
    private String licensePlate;

    @Enumerated(EnumType.STRING)
    @Column(name = "fuel_type", nullable = false, length = 30)
    private FuelType fuelType;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "initial_odometer_km", nullable = false)
    private int initialOdometerKm;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Vehicle() {
    }

    public Vehicle(UUID ownerId, String make, String model, int productionYear, String licensePlate,
                   FuelType fuelType, String currency, int initialOdometerKm) {
        this.ownerId = ownerId;
        update(make, model, productionYear, licensePlate, fuelType, currency, initialOdometerKm);
    }

    public void update(String make, String model, int productionYear, String licensePlate,
                       FuelType fuelType, String currency, int initialOdometerKm) {
        this.make = make;
        this.model = model;
        this.productionYear = productionYear;
        this.licensePlate = licensePlate;
        this.fuelType = fuelType;
        this.currency = currency;
        this.initialOdometerKm = initialOdometerKm;
    }

    public UUID getId() { return id; }
    public UUID getOwnerId() { return ownerId; }
    public String getMake() { return make; }
    public String getModel() { return model; }
    public int getProductionYear() { return productionYear; }
    public String getLicensePlate() { return licensePlate; }
    public FuelType getFuelType() { return fuelType; }
    public String getCurrency() { return currency; }
    public int getInitialOdometerKm() { return initialOdometerKm; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}