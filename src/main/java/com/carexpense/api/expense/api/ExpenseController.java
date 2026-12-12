package com.carexpense.api.expense.api;

import com.carexpense.api.common.CurrentUserProvider;
import com.carexpense.api.expense.domain.ExpenseCategory;
import com.carexpense.api.expense.domain.ExpenseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.UUID;

@RestController
@RequestMapping(value = "/api/v1/vehicles/{vehicleId}/expenses", produces = MediaType.APPLICATION_JSON_VALUE)
public class ExpenseController {
    private final ExpenseService expenses;
    private final CurrentUserProvider currentUser;

    public ExpenseController(ExpenseService expenses, CurrentUserProvider currentUser) {
        this.expenses = expenses;
        this.currentUser = currentUser;
    }

    @PostMapping
    public ResponseEntity<ExpenseResponse> create(@PathVariable UUID vehicleId, @Valid @RequestBody CreateExpenseRequest request) {
        if (request.category() == ExpenseCategory.FUEL) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fuel expenses must be created through the fuel endpoint");
        }
        var details = request.maintenance() == null ? null : new ExpenseService.MaintenanceDetails(
                request.maintenance().workshopName(), request.maintenance().replacedParts(), request.maintenance().warrantyUntil());
        var expense = expenses.create(vehicleId, currentUser.getCurrentUserId(), request.category(), request.expenseDate(),
                request.amount(), request.odometerKm(), request.title(), request.notes(), details);
        var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(expense.getId()).toUri();
        return ResponseEntity.created(location).body(ExpenseResponse.from(expense));
    }

    @GetMapping
    public ResponseEntity<Page<ExpenseResponse>> list(@PathVariable UUID vehicleId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid page or size");
        }
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "expenseDate", "createdAt", "id"));
        return ResponseEntity.ok(expenses.list(vehicleId, currentUser.getCurrentUserId(), pageable).map(ExpenseResponse::from));
    }

    @GetMapping("/{expenseId}")
    public ResponseEntity<ExpenseResponse> get(@PathVariable UUID vehicleId, @PathVariable UUID expenseId) {
        return ResponseEntity.ok(ExpenseResponse.from(expenses.find(vehicleId, currentUser.getCurrentUserId(), expenseId)));
    }

    @DeleteMapping("/{expenseId}")
    @Operation(summary = "Delete a vehicle expense")
    @ApiResponse(responseCode = "204", description = "Expense deleted")
    @ApiResponse(responseCode = "404", description = "Expense not found")
    public ResponseEntity<Void> delete(@PathVariable UUID vehicleId, @PathVariable UUID expenseId) {
        var ownerId = currentUser.getCurrentUserId();
        expenses.find(vehicleId, ownerId, expenseId);
        expenses.delete(ownerId, expenseId);
        return ResponseEntity.noContent().build();
    }
}