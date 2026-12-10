package com.carexpense.api.expense.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExpenseRepository extends JpaRepository<Expense, UUID> {
    List<Expense> findAllByVehicleId(UUID vehicleId);
    Page<Expense> findAllByVehicleId(UUID vehicleId, Pageable pageable);
    Optional<Expense> findByIdAndVehicleId(UUID id, UUID vehicleId);
    List<Expense> findAllByVehicleIdAndCategoryOrderByExpenseDateAscCreatedAtAscIdAsc(UUID vehicleId, ExpenseCategory category);
    @Query("select max(e.odometerKm) from Expense e where e.vehicleId = :vehicleId")
    Integer findMaxOdometerKmByVehicleId(@Param("vehicleId") UUID vehicleId);
}