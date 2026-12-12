package com.carexpense.api.fuel.api;

import com.carexpense.api.common.CurrentUserProvider;
import com.carexpense.api.fuel.domain.FuelService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(value = "/api/v1/fuel-entries", produces = MediaType.APPLICATION_JSON_VALUE)
public class FuelEntryController {
    private final FuelService fuelService;
    private final CurrentUserProvider currentUserProvider;

    public FuelEntryController(FuelService fuelService, CurrentUserProvider currentUserProvider) {
        this.fuelService = fuelService;
        this.currentUserProvider = currentUserProvider;
    }

    @PutMapping("/{fuelEntryId}")
    @Operation(summary = "Update a fuel entry")
    public ResponseEntity<FuelEntryResponse> update(@PathVariable UUID fuelEntryId,
            @Valid @RequestBody UpdateFuelEntryRequest request) {
        var updated = fuelService.update(currentUserProvider.getCurrentUserId(), fuelEntryId, request.expenseDate(),
                request.odometerKm(), request.liters(), request.pricePerLiter(), request.isFullTank(),
                request.stationName(), request.notes());
        return ResponseEntity.ok(new FuelEntryResponse(fuelEntryId, updated.vehicleId(), request.expenseDate(),
                updated.amount(), request.odometerKm(), request.liters(), request.pricePerLiter(), request.isFullTank(),
                request.stationName(), request.notes()));
    }

    @DeleteMapping("/{fuelEntryId}")
    @Operation(summary = "Delete a fuel entry")
    public ResponseEntity<Void> delete(@PathVariable UUID fuelEntryId) {
        fuelService.delete(currentUserProvider.getCurrentUserId(), fuelEntryId);
        return ResponseEntity.noContent().build();
    }
}