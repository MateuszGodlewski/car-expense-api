package com.carexpense.api.expense.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExpenseRepository extends JpaRepository<Expense, UUID> {
    Page<Expense> findAllByVehicleId(UUID vehicleId, Pageable pageable);
    Optional<Expense> findByIdAndVehicleId(UUID id, UUID vehicleId);
    List<Expense> findAllByVehicleIdAndCategoryOrderByExpenseDateAscCreatedAtAscIdAsc(UUID vehicleId, ExpenseCategory category);
}