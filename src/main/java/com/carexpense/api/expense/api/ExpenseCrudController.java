package com.carexpense.api.expense.api;

import com.carexpense.api.common.CurrentUserProvider;
import com.carexpense.api.expense.domain.ExpenseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/expenses")
public class ExpenseCrudController {
    private final ExpenseService expenses;
    private final CurrentUserProvider currentUser;

    public ExpenseCrudController(ExpenseService expenses, CurrentUserProvider currentUser) {
        this.expenses = expenses;
        this.currentUser = currentUser;
    }

    @PutMapping(value = "/{expenseId}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Update an expense")
    @ApiResponse(responseCode = "200", description = "Expense updated")
    @ApiResponse(responseCode = "404", description = "Expense not found")
    public ResponseEntity<ExpenseResponse> update(@PathVariable UUID expenseId, @Valid @RequestBody UpdateExpenseRequest request) {
        var details = request.maintenance() == null ? null : new ExpenseService.MaintenanceDetails(
                request.maintenance().workshopName(), request.maintenance().replacedParts(), request.maintenance().warrantyUntil());
        return ResponseEntity.ok(ExpenseResponse.from(expenses.update(currentUser.getCurrentUserId(), expenseId,
                request.category(), request.expenseDate(), request.amount(), request.odometerKm(), request.title(), request.notes(), details)));
    }

    @DeleteMapping("/{expenseId}")
    @Operation(summary = "Delete an expense")
    @ApiResponse(responseCode = "204", description = "Expense deleted")
    @ApiResponse(responseCode = "404", description = "Expense not found")
    public ResponseEntity<Void> delete(@PathVariable UUID expenseId) {
        expenses.delete(currentUser.getCurrentUserId(), expenseId);
        return ResponseEntity.noContent().build();
    }
}