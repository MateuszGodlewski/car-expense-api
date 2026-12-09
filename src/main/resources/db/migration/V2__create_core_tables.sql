CREATE TABLE users
(
    id                 UUID PRIMARY KEY,
    external_id        VARCHAR(255) UNIQUE,
    email              VARCHAR(255)             NOT NULL UNIQUE,
    display_name       VARCHAR(100)             NOT NULL,
    preferred_currency VARCHAR(3)               NOT NULL DEFAULT 'PLN',
    preferred_language VARCHAR(5)               NOT NULL DEFAULT 'pl',
    created_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE vehicles
(
    id                  UUID PRIMARY KEY,
    owner_id            UUID                     NOT NULL,
    make                VARCHAR(100)             NOT NULL,
    model               VARCHAR(100)             NOT NULL,
    production_year     INTEGER                  NOT NULL,
    license_plate       VARCHAR(20),
    fuel_type           VARCHAR(30)              NOT NULL,
    currency            VARCHAR(3)               NOT NULL DEFAULT 'PLN',
    initial_odometer_km INTEGER                  NOT NULL DEFAULT 0,
    created_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_vehicles_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_vehicles_year CHECK (production_year >= 1900 AND production_year <= 2100),
    CONSTRAINT chk_vehicles_initial_odometer CHECK (initial_odometer_km >= 0)
);

CREATE INDEX idx_vehicles_owner_id ON vehicles (owner_id);

CREATE TABLE expenses
(
    id           UUID PRIMARY KEY,
    vehicle_id   UUID                     NOT NULL,
    category     VARCHAR(30)              NOT NULL,
    expense_date DATE                     NOT NULL,
    amount       NUMERIC(10, 2)           NOT NULL,
    odometer_km  INTEGER,
    title        VARCHAR(150)             NOT NULL,
    notes        TEXT,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_expenses_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id) ON DELETE CASCADE,
    CONSTRAINT chk_expenses_amount CHECK (amount > 0),
    CONSTRAINT chk_expenses_odometer CHECK (odometer_km IS NULL OR odometer_km >= 0)
);

CREATE INDEX idx_expenses_vehicle_date ON expenses (vehicle_id, expense_date DESC);
CREATE INDEX idx_expenses_category ON expenses (vehicle_id, category);

CREATE TABLE fuel_entries
(
    expense_id      UUID PRIMARY KEY,
    liters          NUMERIC(8, 3) NOT NULL,
    price_per_liter NUMERIC(8, 3) NOT NULL,
    is_full_tank    BOOLEAN       NOT NULL DEFAULT TRUE,
    station_name    VARCHAR(100),

    CONSTRAINT fk_fuel_entries_expense FOREIGN KEY (expense_id) REFERENCES expenses (id) ON DELETE CASCADE,
    CONSTRAINT chk_fuel_liters CHECK (liters > 0),
    CONSTRAINT chk_fuel_price CHECK (price_per_liter > 0)
);

CREATE TABLE maintenance_entries
(
    expense_id     UUID PRIMARY KEY,
    workshop_name  VARCHAR(150),
    replaced_parts TEXT,
    warranty_until DATE,

    CONSTRAINT fk_maintenance_entries_expense FOREIGN KEY (expense_id) REFERENCES expenses (id) ON DELETE CASCADE
);

CREATE TABLE reminders
(
    id              UUID PRIMARY KEY,
    vehicle_id      UUID                     NOT NULL,
    title           VARCHAR(150)             NOT NULL,
    type            VARCHAR(30)              NOT NULL,
    due_date        DATE,
    due_odometer_km INTEGER,
    is_completed    BOOLEAN                  NOT NULL DEFAULT FALSE,
    notes           TEXT,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_reminders_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id) ON DELETE CASCADE,
    CONSTRAINT chk_reminders_target CHECK (due_date IS NOT NULL OR due_odometer_km IS NOT NULL)
);

CREATE INDEX idx_reminders_vehicle_id ON reminders (vehicle_id);
