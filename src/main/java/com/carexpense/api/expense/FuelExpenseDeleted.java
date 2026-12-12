package com.carexpense.api.expense;

import java.util.UUID;

public record FuelExpenseDeleted(UUID vehicleId, UUID ownerId) {}