package com.carexpense.api.fuel.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface FuelEntryRepository extends JpaRepository<FuelEntry, UUID> {
}