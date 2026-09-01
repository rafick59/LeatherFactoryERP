CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE lots (
    id VARCHAR(40) PRIMARY KEY,
    supplier_name VARCHAR(255) NOT NULL,
    hide_kind VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    reception_date DATE NOT NULL,
    received_weight_kg NUMERIC(14, 3) NOT NULL,
    received_pieces INTEGER NOT NULL,
    drum_number VARCHAR(100),
    notes VARCHAR(2000),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE chemical_products (
    id VARCHAR(40) PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE,
    unit VARCHAR(30) NOT NULL,
    stock NUMERIC(14, 3) NOT NULL,
    min_stock NUMERIC(14, 3) NOT NULL
);

CREATE TABLE treatment_records (
    id UUID PRIMARY KEY,
    lot_id VARCHAR(40) NOT NULL REFERENCES lots(id),
    stage VARCHAR(30) NOT NULL,
    started_at TIMESTAMP NOT NULL,
    completed_at TIMESTAMP NOT NULL,
    operator_name VARCHAR(255) NOT NULL,
    drum_number VARCHAR(100) NOT NULL,
    input_pieces INTEGER NOT NULL,
    output_pieces INTEGER NOT NULL,
    waste_pieces INTEGER NOT NULL,
    water_volume_litres NUMERIC(14, 3) NOT NULL,
    temperature_start_c NUMERIC(6, 2),
    temperature_end_c NUMERIC(6, 2),
    ph_start NUMERIC(5, 2),
    ph_end NUMERIC(5, 2),
    treatment_minutes INTEGER NOT NULL,
    notes VARCHAR(2000)
);

CREATE TABLE treatment_chemical_usages (
    id UUID PRIMARY KEY,
    treatment_id UUID NOT NULL REFERENCES treatment_records(id) ON DELETE CASCADE,
    chemical_id VARCHAR(40) NOT NULL REFERENCES chemical_products(id),
    quantity NUMERIC(14, 3) NOT NULL
);

CREATE TABLE chemical_stock_movements (
    id UUID PRIMARY KEY,
    chemical_id VARCHAR(40) NOT NULL REFERENCES chemical_products(id),
    quantity NUMERIC(14, 3) NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE lot_events (
    id UUID PRIMARY KEY,
    lot_id VARCHAR(40) NOT NULL REFERENCES lots(id),
    event_type VARCHAR(40) NOT NULL,
    title VARCHAR(255) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_lot_events_occurred_at ON lot_events (occurred_at DESC);
CREATE INDEX idx_treatment_records_lot_stage ON treatment_records (lot_id, stage);
CREATE INDEX idx_chemical_movements_chemical ON chemical_stock_movements (chemical_id, occurred_at DESC);
