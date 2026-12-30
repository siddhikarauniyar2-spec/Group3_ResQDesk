-- Shared ResQDesk Donation schema (fresh tables only).
-- If either Donation table already exists, inspect and migrate it; never DROP the team database.
CREATE DATABASE IF NOT EXISTS resqdesk_db
CHARACTER SET utf8mb4;
USE resqdesk_db;

CREATE TABLE IF NOT EXISTS donations (
    donation_id INT AUTO_INCREMENT PRIMARY KEY,
    donor_name VARCHAR(150) NOT NULL,
    donor_contact VARCHAR(10) NULL,
    donation_type ENUM('Goods', 'Cash') NOT NULL,
    item_name VARCHAR(150),
    unit VARCHAR(30),
    quantity DECIMAL(14,3),
    cash_amount DECIMAL(14,2),
    donation_date DATE NOT NULL,
    notes VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_donation_value CHECK (
        (donation_type = 'Cash'
         AND cash_amount IS NOT NULL AND cash_amount > 0
         AND quantity IS NULL
         AND item_name IS NULL AND unit IS NULL)
        OR
        (donation_type = 'Goods'
         AND item_name IS NOT NULL
         AND unit IS NOT NULL
         AND quantity IS NOT NULL AND quantity > 0
         AND cash_amount IS NULL)
    )
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS donation_allocations (
    allocation_id INT AUTO_INCREMENT PRIMARY KEY,
    donation_id INT NOT NULL,
    allocated_to VARCHAR(150) NOT NULL,
    quantity DECIMAL(14,3),
    cash_amount DECIMAL(14,2),
    allocation_date DATE NOT NULL,
    allocation_status ENUM('ALLOCATED', 'DISTRIBUTED')
        NOT NULL DEFAULT 'ALLOCATED',
    distributed_date DATE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_donation_allocation
        FOREIGN KEY (donation_id)
        REFERENCES donations(donation_id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_allocation_value CHECK (
        (quantity IS NOT NULL AND quantity > 0
         AND cash_amount IS NULL)
        OR
        (cash_amount IS NOT NULL AND cash_amount > 0
         AND quantity IS NULL)
    )
) ENGINE=InnoDB;

SHOW TABLES;
DESCRIBE donations;
DESCRIBE donation_allocations;
