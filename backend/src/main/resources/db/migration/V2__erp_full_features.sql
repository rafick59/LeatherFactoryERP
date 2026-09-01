-- Fonctionnalités ERP : fournisseurs, clients, répartitions qualité, ventes, rôles et utilisateurs

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- Fournisseurs
CREATE TABLE IF NOT EXISTS suppliers (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE,
    phone VARCHAR(50),
    address VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

-- Clients
CREATE TABLE IF NOT EXISTS clients (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE,
    phone VARCHAR(50),
    address VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

-- Lot quality balances: multiple quality grades per lot
CREATE TABLE IF NOT EXISTS lot_quality_balances (
    id UUID PRIMARY KEY,
    lot_id VARCHAR(40) NOT NULL REFERENCES lots(id) ON DELETE CASCADE,
    quality VARCHAR(30) NOT NULL,
    pieces INTEGER NOT NULL DEFAULT 0 CHECK (pieces >= 0),
    kilograms NUMERIC(14, 3) NOT NULL DEFAULT 0 CHECK (kilograms >= 0),
    square_feet NUMERIC(14, 3) NOT NULL DEFAULT 0 CHECK (square_feet >= 0),
    UNIQUE (lot_id, quality)
);
CREATE INDEX IF NOT EXISTS idx_lqb_lot ON lot_quality_balances (lot_id);

-- Add purchase amount to lots (used by purchases)
ALTER TABLE lots ADD COLUMN IF NOT EXISTS purchase_amount NUMERIC(14, 2) NOT NULL DEFAULT 0;

-- Ventes
CREATE TABLE IF NOT EXISTS sales (
    id VARCHAR(40) PRIMARY KEY,
    lot_id VARCHAR(40) NOT NULL REFERENCES lots(id),
    client_id UUID REFERENCES clients(id),
    sale_date TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    quality VARCHAR(30) NOT NULL,
    unit VARCHAR(30) NOT NULL,
    quantity NUMERIC(14, 3) NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(14, 2) NOT NULL CHECK (unit_price >= 0),
    total_amount NUMERIC(14, 2) NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_sales_lot ON sales (lot_id, sale_date DESC);

-- Ventes status for lots
ALTER TABLE lots ADD COLUMN IF NOT EXISTS sale_status VARCHAR(30) NOT NULL DEFAULT 'NON_VENDU';

-- Rôles
CREATE TABLE IF NOT EXISTS roles (
    id VARCHAR(40) PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

-- Utilisateurs de l’application pour l’authentification
CREATE TABLE IF NOT EXISTS app_users (
    id UUID PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(255) NOT NULL,
    role_id VARCHAR(40) NOT NULL REFERENCES roles(id),
    cin VARCHAR(20) NOT NULL DEFAULT '',
    adresse VARCHAR(500) NOT NULL DEFAULT '',
    telephone VARCHAR(30) NOT NULL DEFAULT '',
    actif BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_app_users_role ON app_users (role_id);

-- Unité des mouvements de stock chimique pour l’historique
ALTER TABLE chemical_stock_movements ADD COLUMN IF NOT EXISTS unit VARCHAR(30) NOT NULL DEFAULT '';

-- Initialisation des rôles (id = nom)
INSERT INTO roles (id, name) VALUES
    ('administrateur', 'administrateur'),
    ('responsable production', 'responsable production')
ON CONFLICT (id) DO NOTHING;

-- Création du compte administrateur initial
INSERT INTO app_users (id, username, password_hash, full_name, role_id, cin, adresse, telephone, actif)
SELECT gen_random_uuid(), 'admin',
    crypt('rafik', gen_salt('bf')),
    'Administrateur', 'administrateur', '10010010', 'Zone industrielle', '21234567', true
WHERE NOT EXISTS (SELECT 1 FROM app_users WHERE username = 'admin');

-- Initialisation des fournisseurs
INSERT INTO suppliers (id, name, phone, address, created_at)
SELECT gen_random_uuid(), 'Collecte Nord', '+213 000 000 001', 'Zone Nord', now()
WHERE NOT EXISTS (SELECT 1 FROM suppliers WHERE name = 'Collecte Nord');

INSERT INTO suppliers (id, name, phone, address, created_at)
SELECT gen_random_uuid(), 'Abattoir Centre', '+213 000 000 002', 'Zone Centre', now()
WHERE NOT EXISTS (SELECT 1 FROM suppliers WHERE name = 'Abattoir Centre');

INSERT INTO suppliers (id, name, phone, address, created_at)
SELECT gen_random_uuid(), 'Depot Sud', '+213 000 000 003', 'Zone Sud', now()
WHERE NOT EXISTS (SELECT 1 FROM suppliers WHERE name = 'Depot Sud');

-- Initialisation des clients
INSERT INTO clients (id, name, phone, address, created_at)
SELECT gen_random_uuid(), 'Client export', '+213 000 000 101', 'Port sec', now()
WHERE NOT EXISTS (SELECT 1 FROM clients WHERE name = 'Client export');

INSERT INTO clients (id, name, phone, address, created_at)
SELECT gen_random_uuid(), 'Tannerie locale', '+213 000 000 102', 'Zone industrielle', now()
WHERE NOT EXISTS (SELECT 1 FROM clients WHERE name = 'Tannerie locale');