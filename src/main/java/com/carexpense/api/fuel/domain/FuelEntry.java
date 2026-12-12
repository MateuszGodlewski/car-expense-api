package com.carexpense.api.fuel.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "fuel_entries")
public class FuelEntry {
    @Id
    @Column(name = "expense_id")
    private UUID expenseId;

    @Column(nullable = false, precision = 8, scale = 3)
    private BigDecimal liters;

    @Column(name = "price_per_liter", nullable = false, precision = 8, scale = 3)
    private BigDecimal pricePerLiter;

    @Column(name = "is_full_tank", nullable = false)
    private boolean fullTank;

    @Column(name = "station_name", length = 100)
    private String stationName;

    protected FuelEntry() {
    }

    public FuelEntry(UUID expenseId, BigDecimal liters, BigDecimal pricePerLiter, boolean fullTank, String stationName) {
        this.expenseId = expenseId;
        update(liters, pricePerLiter, fullTank, stationName);
    }

    public void update(BigDecimal liters, BigDecimal pricePerLiter, boolean fullTank, String stationName) {
        this.liters = liters;
        this.pricePerLiter = pricePerLiter;
        this.fullTank = fullTank;
        this.stationName = stationName;
    }

    public UUID getExpenseId() { return expenseId; }
    public BigDecimal getLiters() { return liters; }
    public BigDecimal getPricePerLiter() { return pricePerLiter; }
    public boolean isFullTank() { return fullTank; }
    public String getStationName() { return stationName; }
}