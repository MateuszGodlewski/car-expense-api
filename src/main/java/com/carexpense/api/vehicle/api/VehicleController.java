package com.carexpense.api.vehicle.api;

import com.carexpense.api.common.ApiErrorResponse;
import com.carexpense.api.common.CurrentUserProvider;
import com.carexpense.api.vehicle.domain.VehicleService;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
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
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(value = "/api/v1/vehicles", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Vehicles", description = "Manage the current user's vehicles")
public class VehicleController {
    private final VehicleService vehicleService;
    private final CurrentUserProvider currentUserProvider;

    public VehicleController(VehicleService vehicleService, CurrentUserProvider currentUserProvider) {
        this.vehicleService = vehicleService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping
    @Operation(summary = "Create a vehicle")
    @ApiResponses({
            @ApiResponse(responseCode = "400", description = "Invalid vehicle data",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Vehicle not found",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<VehicleResponse> createVehicle(@Valid @RequestBody CreateVehicleRequest request) {
        var vehicle = vehicleService.create(currentUserProvider.getCurrentUserId(), request.make(), request.model(),
                request.productionYear(), request.licensePlate(), request.fuelType(), request.currency(),
                request.initialOdometerKm());
        var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(vehicle.getId()).toUri();
        return ResponseEntity.created(location).body(VehicleResponse.from(vehicle));
    }

    @GetMapping
    @Operation(summary = "List the current user's vehicles")
    public ResponseEntity<List<VehicleResponse>> getUserVehicles() {
        return ResponseEntity.ok(vehicleService.list(currentUserProvider.getCurrentUserId()).stream()
                .map(VehicleResponse::from).toList());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a vehicle")
    public ResponseEntity<VehicleResponse> getVehicle(@PathVariable UUID id) {
        return ResponseEntity.ok(VehicleResponse.from(vehicleService.findById(currentUserProvider.getCurrentUserId(), id)));
    }

    @PutMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Update a vehicle")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Vehicle updated"),
            @ApiResponse(responseCode = "400", description = "Invalid vehicle data"),
            @ApiResponse(responseCode = "404", description = "Vehicle not found")
    })
    public ResponseEntity<VehicleResponse> updateVehicle(@PathVariable UUID id,
                                                          @Valid @RequestBody UpdateVehicleRequest request) {
        var vehicle = vehicleService.update(currentUserProvider.getCurrentUserId(), id, request.make(), request.model(),
                request.productionYear(), request.licensePlate(), request.fuelType(), request.currency(),
                request.initialOdometerKm());
        return ResponseEntity.ok(VehicleResponse.from(vehicle));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a vehicle")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Vehicle deleted"),
            @ApiResponse(responseCode = "404", description = "Vehicle not found")
    })
    public ResponseEntity<Void> deleteVehicle(@PathVariable UUID id) {
        vehicleService.delete(currentUserProvider.getCurrentUserId(), id);
        return ResponseEntity.noContent().build();
    }
}