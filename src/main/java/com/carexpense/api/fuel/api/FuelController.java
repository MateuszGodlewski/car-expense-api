package com.carexpense.api.fuel.api;

import com.carexpense.api.common.CurrentUserProvider;
import com.carexpense.api.fuel.domain.FuelHistoryItem;
import com.carexpense.api.fuel.domain.FuelService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(value = "/api/v1/vehicles/{vehicleId}/fuel-entries", produces = MediaType.APPLICATION_JSON_VALUE)
public class FuelController {
    private final FuelService fuelService;
    private final CurrentUserProvider currentUserProvider;

    public FuelController(FuelService fuelService, CurrentUserProvider currentUserProvider) {
        this.fuelService = fuelService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping
    public ResponseEntity<CreatedFuelResponse> create(@PathVariable UUID vehicleId,
            @Valid @RequestBody CreateFuelRequest request) {
        var id = fuelService.create(vehicleId, currentUserProvider.getCurrentUserId(), request.date(), request.amount(),
                request.odometerKm(), request.title(), request.notes(), request.liters(), request.pricePerLiter(),
                request.fullTank(), request.stationName());
        return ResponseEntity.status(201).body(new CreatedFuelResponse(id));
    }

    @GetMapping
    public ResponseEntity<List<FuelHistoryItem>> history(@PathVariable UUID vehicleId) {
        return ResponseEntity.ok(fuelService.history(vehicleId, currentUserProvider.getCurrentUserId()));
    }

    public record CreatedFuelResponse(UUID expenseId) {
    }
}