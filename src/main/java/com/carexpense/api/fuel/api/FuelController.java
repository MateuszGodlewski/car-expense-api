package com.carexpense.api.fuel.api;

import com.carexpense.api.common.CurrentUserProvider;
import com.carexpense.api.fuel.domain.FuelHistoryItem;
import com.carexpense.api.fuel.domain.FuelService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(value = "/api/v1/vehicles/{vehicleId}/fuel-entries", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Fuel", description = "Manage fuel entries and calculated fuel history")
public class FuelController {
    private final FuelService fuelService;
    private final CurrentUserProvider currentUserProvider;

    public FuelController(FuelService fuelService, CurrentUserProvider currentUserProvider) {
        this.fuelService = fuelService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping
    @Operation(summary = "Create a fuel entry")
    public ResponseEntity<CreatedFuelResponse> create(@PathVariable UUID vehicleId,
            @Valid @RequestBody CreateFuelRequest request) {
        var id = fuelService.create(vehicleId, currentUserProvider.getCurrentUserId(), request.date(), request.amount(),
                request.odometerKm(), request.title(), request.notes(), request.liters(), request.pricePerLiter(),
                request.fullTank(), request.stationName());
        return ResponseEntity.status(201).body(new CreatedFuelResponse(id));
    }

    @GetMapping
    @Operation(summary = "Get recalculated fuel history")
    public ResponseEntity<List<FuelHistoryItem>> history(@PathVariable UUID vehicleId) {
        return ResponseEntity.ok(fuelService.history(vehicleId, currentUserProvider.getCurrentUserId()));
    }

    @PutMapping("/{expenseId}")
    @Operation(summary = "Update a fuel entry")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Fuel entry updated"),
            @ApiResponse(responseCode = "400", description = "Invalid fuel data"),
            @ApiResponse(responseCode = "404", description = "Vehicle or fuel entry not found")
    })
    public ResponseEntity<Void> update(@PathVariable UUID vehicleId, @PathVariable UUID expenseId,
            @Valid @RequestBody CreateFuelRequest request) {
        fuelService.update(vehicleId, currentUserProvider.getCurrentUserId(), expenseId, request.date(), request.amount(),
                request.odometerKm(), request.title(), request.notes(), request.liters(), request.pricePerLiter(),
                request.fullTank(), request.stationName());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{expenseId}")
    @Operation(summary = "Delete a fuel entry")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Fuel entry deleted"),
            @ApiResponse(responseCode = "404", description = "Vehicle or fuel entry not found")
    })
    public ResponseEntity<Void> delete(@PathVariable UUID vehicleId, @PathVariable UUID expenseId) {
        fuelService.delete(vehicleId, currentUserProvider.getCurrentUserId(), expenseId);
        return ResponseEntity.noContent().build();
    }

    public record CreatedFuelResponse(UUID expenseId) {
    }
}