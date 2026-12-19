-- ============================================================================
-- Blinks Technology Repair Center — Final Database Script (DDL + DML + Logic)
-- Schema: repair_shop | PostgreSQL
-- ============================================================================

CREATE SCHEMA IF NOT EXISTS repair_shop;
SET search_path TO repair_shop;

-- ==================== 1. CREATE TABLES (7 TABLES) ====================

CREATE TABLE IF NOT EXISTS customer (
                                        customer_id   SERIAL,
                                        first_name    VARCHAR(50)  NOT NULL,
    last_name     VARCHAR(50)  NOT NULL,
    phone         VARCHAR(20)  NOT NULL,
    email         VARCHAR(100),
    CONSTRAINT pk_customer PRIMARY KEY (customer_id),
    CONSTRAINT uq_customer_email UNIQUE (email)
    );

CREATE TABLE IF NOT EXISTS device (
                                      serial_number VARCHAR(50)  NOT NULL,
    customer_id   INTEGER      NOT NULL,
    device_type   VARCHAR(30)  NOT NULL,
    brand         VARCHAR(50)  NOT NULL,
    model         VARCHAR(100) NOT NULL,
    CONSTRAINT pk_device PRIMARY KEY (serial_number),
    CONSTRAINT chk_device_type CHECK (
                                         device_type IN ('Laptop', 'Smartphone', 'Desktop', 'Tablet', 'Console')
    )
    );

CREATE TABLE IF NOT EXISTS technician (
                                          employee_id    SERIAL,
                                          supervisor_id  INTEGER,
                                          first_name     VARCHAR(50)    NOT NULL,
    last_name      VARCHAR(50)    NOT NULL,
    phone          VARCHAR(20)    NOT NULL,
    address        VARCHAR(150)   NOT NULL,
    salary         NUMERIC(10, 2) NOT NULL,
    specialization VARCHAR(80)    NOT NULL,
    CONSTRAINT pk_technician PRIMARY KEY (employee_id),
    CONSTRAINT chk_technician_salary CHECK (salary > 0)
    );

CREATE TABLE IF NOT EXISTS repair_ticket (
                                             ticket_number     SERIAL,
                                             serial_number     VARCHAR(50)    NOT NULL,
    employee_id       INTEGER        NOT NULL,
    creation_date     DATE           NOT NULL DEFAULT CURRENT_DATE,
    completion_date   DATE,
    issue_description TEXT           NOT NULL,
    status            VARCHAR(20)    NOT NULL DEFAULT 'Pending',
    estimated_cost    NUMERIC(10, 2) NOT NULL,
    labor_cost        NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    CONSTRAINT pk_repair_ticket PRIMARY KEY (ticket_number),
    CONSTRAINT chk_ticket_status CHECK (
                                           status IN ('Pending', 'In Progress', 'Waiting for Parts', 'Completed', 'Delivered')
    ),
    CONSTRAINT chk_ticket_costs CHECK (estimated_cost >= 0 AND labor_cost >= 0),
    CONSTRAINT chk_ticket_dates CHECK (
                                          completion_date IS NULL OR completion_date >= creation_date
                                      )
    );

CREATE TABLE IF NOT EXISTS spare_part (
                                          part_id        SERIAL,
                                          part_name      VARCHAR(100)   NOT NULL,
    unit_price     NUMERIC(10, 2) NOT NULL,
    stock_quantity INTEGER        NOT NULL DEFAULT 0,
    CONSTRAINT pk_spare_part PRIMARY KEY (part_id),
    CONSTRAINT uq_spare_part_name UNIQUE (part_name),
    CONSTRAINT chk_part_price CHECK (unit_price >= 0),
    CONSTRAINT chk_part_stock CHECK (stock_quantity >= 0)
    );

CREATE TABLE IF NOT EXISTS ticket_part (
                                           ticket_number      INTEGER        NOT NULL,
                                           part_id            INTEGER        NOT NULL,
                                           quantity_used      INTEGER        NOT NULL,
                                           unit_price_at_time NUMERIC(10, 2) NOT NULL,
    CONSTRAINT pk_ticket_part PRIMARY KEY (ticket_number, part_id),
    CONSTRAINT chk_tp_qty CHECK (quantity_used > 0),
    CONSTRAINT chk_tp_price CHECK (unit_price_at_time >= 0)
    );

CREATE TABLE IF NOT EXISTS app_user (
                                        user_id       SERIAL PRIMARY KEY,
                                        employee_id   INT UNIQUE REFERENCES repair_shop.technician(employee_id) ON DELETE SET NULL,
    username      VARCHAR(50)  UNIQUE NOT NULL,
    password_hash VARCHAR(64)  NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('Admin', 'Supervisor', 'Technician')),
    created_at    TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
    );

-- ==================== 2. FOREIGN KEYS & CHECKS ====================

ALTER TABLE device
    ADD CONSTRAINT fk_device_customer
        FOREIGN KEY (customer_id)
            REFERENCES customer (customer_id)
            ON UPDATE CASCADE
            ON DELETE RESTRICT;

ALTER TABLE technician
    ADD CONSTRAINT fk_technician_supervisor
        FOREIGN KEY (supervisor_id)
            REFERENCES technician (employee_id)
            ON UPDATE CASCADE
            ON DELETE SET NULL;

ALTER TABLE technician
    ADD CONSTRAINT chk_no_self_supervision
        CHECK (supervisor_id IS NULL OR supervisor_id <> employee_id);

ALTER TABLE repair_ticket
    ADD CONSTRAINT fk_ticket_device
        FOREIGN KEY (serial_number)
            REFERENCES device (serial_number)
            ON UPDATE CASCADE
            ON DELETE RESTRICT;

ALTER TABLE repair_ticket
    ADD CONSTRAINT fk_ticket_technician
        FOREIGN KEY (employee_id)
            REFERENCES technician (employee_id)
            ON UPDATE CASCADE
            ON DELETE RESTRICT;

ALTER TABLE ticket_part
    ADD CONSTRAINT fk_tp_ticket
        FOREIGN KEY (ticket_number)
            REFERENCES repair_ticket (ticket_number)
            ON UPDATE CASCADE
            ON DELETE CASCADE;

ALTER TABLE ticket_part
    ADD CONSTRAINT fk_tp_part
        FOREIGN KEY (part_id)
            REFERENCES spare_part (part_id)
            ON UPDATE CASCADE
            ON DELETE RESTRICT;

-- ==================== 3. SEED DATA (DML) ====================

INSERT INTO customer (customer_id, first_name, last_name, phone, email) VALUES
                                                                            (1, 'Ahmad',  'Mansour',  '0599-112233', 'ahmad.mansour@email.com'),
                                                                            (2, 'Lina',   'Khoury',   '0598-223344', 'lina.khoury@email.com'),
                                                                            (3, 'Omar',   'Nasser',   '0597-334455', 'omar.nasser@email.com'),
                                                                            (4, 'Rana',   'Haddad',   '0595-445566', 'rana.haddad@email.com'),
                                                                            (5, 'Tariq',  'Saleh',    '0592-556677', 'tariq.saleh@email.com'),
                                                                            (6, 'Nour',   'Jaber',    '0594-667788', 'nour.jaber@email.com');

INSERT INTO device (serial_number, customer_id, device_type, brand, model) VALUES
                                                                               ('SN-DL-9001', 1, 'Laptop',     'Dell',    'XPS 15 9520'),
                                                                               ('SN-AP-4421', 2, 'Smartphone', 'Apple',   'iPhone 14 Pro'),
                                                                               ('SN-LN-7712', 3, 'Laptop',     'Lenovo',  'ThinkPad X1 Carbon'),
                                                                               ('SN-SM-3189', 4, 'Tablet',     'Samsung', 'Galaxy Tab S9'),
                                                                               ('SN-SN-5504', 5, 'Console',    'Sony',    'PlayStation 5'),
                                                                               ('SN-HP-8830', 6, 'Desktop',    'HP',      'EliteDesk 800 G6');

INSERT INTO technician (employee_id, supervisor_id, first_name, last_name, phone, address, salary, specialization) VALUES
                                                                                                                       (101, NULL, 'Khaled', 'Barakat', '0599-800101', 'Rafidia St, Nablus',  4500.00, 'Micro-Soldering'),
                                                                                                                       (102, NULL, 'Sami',   'Qasim',   '0598-800102', 'Faisal St, Nablus',   4200.00, 'OS & Data Recovery'),
                                                                                                                       (103, 101,  'Yousef', 'Abed',    '0597-800103', 'Al-Makhfiya, Nablus', 3100.00, 'Screen Replacement'),
                                                                                                                       (104, 101,  'Dina',   'Shaker',  '0595-800104', 'Al-Junaid, Nablus',   3300.00, 'Board Diagnostics'),
                                                                                                                       (105, 102,  'Fadi',   'Zidan',   '0592-800105', 'Al-Maajin, Nablus',   2900.00, 'Console & Cooling'),
                                                                                                                       (106, 102,  'Hala',   'Odeh',    '0594-800106', 'Tunis St, Nablus',    3000.00, 'Software & BIOS');

INSERT INTO spare_part (part_id, part_name, unit_price, stock_quantity) VALUES
                                                                            (1, 'NVMe SSD 1TB',                85.00, 15),
                                                                            (2, 'iPhone 14 Pro OLED Screen',  180.00,  8),
                                                                            (3, 'Laptop 16GB DDR5 RAM',        55.00, 20),
                                                                            (4, 'PS5 HDMI 2.1 Port',           25.00, 12),
                                                                            (5, 'USB-C Charging Port IC',      18.00, 30),
                                                                            (6, 'Thermal Paste & Cooling Pad', 12.00, 40);

INSERT INTO repair_ticket (
    ticket_number, serial_number, employee_id, creation_date, completion_date,
    issue_description, status, estimated_cost, labor_cost
) VALUES
      (1001, 'SN-DL-9001', 102, '2026-11-01', '2026-11-03', 'Failing SSD and slow boot; upgrade storage and RAM.',      'Delivered',         190.00, 50.00),
      (1002, 'SN-AP-4421', 103, '2026-11-05', '2026-11-06', 'Cracked OLED display after drop; touch unresponsive.',     'Completed',         230.00, 45.00),
      (1003, 'SN-LN-7712', 101, '2026-11-10', NULL,         'Device not charging via USB-C; suspected charging IC.',    'In Progress',        95.00, 60.00),
      (1004, 'SN-SM-3189', 104, '2026-11-12', NULL,         'Intermittent power loss and overheating during video.',    'Waiting for Parts',  70.00, 40.00),
      (1005, 'SN-SN-5504', 105, '2026-11-15', '2026-11-17', 'No video output; damaged HDMI port and dusty heatsink.',   'Completed',          90.00, 50.00),
      (1006, 'SN-HP-8830', 106, '2026-11-20', NULL,         'Corrupted BIOS and Windows boot loop; software recovery.', 'Pending',            45.00, 45.00);

INSERT INTO ticket_part (ticket_number, part_id, quantity_used, unit_price_at_time) VALUES
                                                                                        (1001, 1, 1,  85.00),
                                                                                        (1001, 3, 1,  55.00),
                                                                                        (1002, 2, 1, 180.00),
                                                                                        (1003, 5, 1,  18.00),
                                                                                        (1005, 4, 1,  25.00),
                                                                                        (1005, 6, 1,  12.00);

-- Seed 3 ready-to-test accounts (password for all 3: blinks2026)
INSERT INTO app_user (employee_id, username, password_hash, full_name, role) VALUES
                                                                                 (NULL, 'admin',  encode(sha256('blinks2026'::bytea), 'hex'), 'Blinks Manager', 'Admin'),
                                                                                 (101,  'khaled', encode(sha256('blinks2026'::bytea), 'hex'), 'Khaled Barakat', 'Supervisor'),
                                                                                 (102,  'sami',   encode(sha256('blinks2026'::bytea), 'hex'), 'Sami Qasim',     'Supervisor')
    ON CONFLICT (username) DO NOTHING;

-- Sync SERIAL sequences after manual-ID inserts
SELECT setval(pg_get_serial_sequence('repair_shop.customer', 'customer_id'), COALESCE((SELECT MAX(customer_id) FROM customer), 1));
SELECT setval(pg_get_serial_sequence('repair_shop.technician', 'employee_id'), COALESCE((SELECT MAX(employee_id) FROM technician), 1));
SELECT setval(pg_get_serial_sequence('repair_shop.spare_part', 'part_id'), COALESCE((SELECT MAX(part_id) FROM spare_part), 1));
SELECT setval(pg_get_serial_sequence('repair_shop.repair_ticket', 'ticket_number'), COALESCE((SELECT MAX(ticket_number) FROM repair_ticket), 1));

-- ==================== 4. FUNCTIONS & TRIGGERS (PL/pgSQL) ====================

-- Trigger Function 1: Automatically deduct/restore spare part stock
CREATE OR REPLACE FUNCTION repair_shop.fn_manage_part_stock()
RETURNS TRIGGER AS $$
DECLARE
v_current_stock INT;
    v_diff INT;
BEGIN
    IF TG_OP = 'INSERT' THEN
SELECT stock_quantity INTO v_current_stock
FROM repair_shop.spare_part
WHERE part_id = NEW.part_id;

IF v_current_stock < NEW.quantity_used THEN
            RAISE EXCEPTION 'Insufficient stock! Only % left in inventory.', v_current_stock;
END IF;

UPDATE repair_shop.spare_part
SET stock_quantity = stock_quantity - NEW.quantity_used
WHERE part_id = NEW.part_id;

RETURN NEW;

ELSIF TG_OP = 'DELETE' THEN
UPDATE repair_shop.spare_part
SET stock_quantity = stock_quantity + OLD.quantity_used
WHERE part_id = OLD.part_id;

RETURN OLD;

ELSIF TG_OP = 'UPDATE' THEN
        v_diff := NEW.quantity_used - OLD.quantity_used;
        IF v_diff > 0 THEN
SELECT stock_quantity INTO v_current_stock
FROM repair_shop.spare_part
WHERE part_id = NEW.part_id;

IF v_current_stock < v_diff THEN
                RAISE EXCEPTION 'Insufficient stock! Only % additional units available.', v_current_stock;
END IF;
END IF;

UPDATE repair_shop.spare_part
SET stock_quantity = stock_quantity - v_diff
WHERE part_id = NEW.part_id;

RETURN NEW;
END IF;
RETURN NULL;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_manage_part_stock ON repair_shop.ticket_part;

CREATE TRIGGER trg_manage_part_stock
    BEFORE INSERT OR UPDATE OR DELETE ON repair_shop.ticket_part
    FOR EACH ROW
    EXECUTE FUNCTION repair_shop.fn_manage_part_stock();

-- Function 2: Calculate total ticket cost (Labor + Spare Parts Used)
CREATE OR REPLACE FUNCTION repair_shop.fn_calculate_ticket_total(p_ticket_number INT)
RETURNS NUMERIC(10, 2) AS $$
DECLARE
v_labor NUMERIC(10, 2);
    v_parts NUMERIC(10, 2);
BEGIN
SELECT COALESCE(labor_cost, 0) INTO v_labor
FROM repair_shop.repair_ticket
WHERE ticket_number = p_ticket_number;

SELECT COALESCE(SUM(quantity_used * unit_price_at_time), 0) INTO v_parts
FROM repair_shop.ticket_part
WHERE ticket_number = p_ticket_number;

RETURN COALESCE(v_labor, 0) + COALESCE(v_parts, 0);
END;
$$ LANGUAGE plpgsql;

-- Trigger Function 3: Automatically sync app_user.role with supervision hierarchy
CREATE OR REPLACE FUNCTION repair_shop.fn_sync_user_role()
RETURNS TRIGGER AS $$
BEGIN
    IF TG_OP IN ('INSERT', 'UPDATE') THEN
UPDATE repair_shop.app_user u
SET role = CASE
               WHEN NEW.supervisor_id IS NULL
                   OR EXISTS (SELECT 1 FROM repair_shop.technician sub WHERE sub.supervisor_id = NEW.employee_id)
                   THEN 'Supervisor'
               ELSE 'Technician'
    END
WHERE u.employee_id = NEW.employee_id
  AND u.role <> 'Admin';
END IF;

    IF TG_OP IN ('INSERT', 'UPDATE') AND NEW.supervisor_id IS NOT NULL THEN
UPDATE repair_shop.app_user u
SET role = 'Supervisor'
WHERE u.employee_id = NEW.supervisor_id
  AND u.role <> 'Admin';
END IF;

    IF TG_OP IN ('UPDATE', 'DELETE') AND OLD.supervisor_id IS NOT NULL THEN
UPDATE repair_shop.app_user u
SET role = CASE
               WHEN EXISTS (SELECT 1 FROM repair_shop.technician t WHERE t.employee_id = OLD.supervisor_id AND t.supervisor_id IS NULL)
                   OR EXISTS (SELECT 1 FROM repair_shop.technician sub WHERE sub.supervisor_id = OLD.supervisor_id)
                   THEN 'Supervisor'
               ELSE 'Technician'
    END
WHERE u.employee_id = OLD.supervisor_id
  AND u.role <> 'Admin';
END IF;

RETURN CASE WHEN TG_OP = 'DELETE' THEN OLD ELSE NEW END;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_sync_user_role ON repair_shop.technician;

CREATE TRIGGER trg_sync_user_role
    AFTER INSERT OR UPDATE OF supervisor_id OR DELETE ON repair_shop.technician
    FOR EACH ROW
    EXECUTE FUNCTION repair_shop.fn_sync_user_role();
