# ResQDesk – Dashboard

Shows the total figures, urgent requests, shelter space and distributed items for the coordinator.

**Run this feature:** open `src/group_test_main/DashboardMain.java` in NetBeans and choose **Run File**.

## 1. Create Database

```sql
CREATE DATABASE IF NOT EXISTS resqdesk_db;

USE resqdesk_db;
```

## 2. Create Tables

Run the tables in this order. A table that already exists is not changed.

### citizens

```sql
CREATE TABLE IF NOT EXISTS citizens (
    citizen_id INT AUTO_INCREMENT PRIMARY KEY,
    citizen_code VARCHAR(32) NOT NULL UNIQUE,
    full_name VARCHAR(150) NOT NULL,
    contact_number VARCHAR(25) NULL,
    email VARCHAR(150) NULL,
    ward_no TINYINT UNSIGNED NULL,
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_citizen_ward CHECK (ward_no IS NULL OR ward_no BETWEEN 1 AND 13)
);
```

### aid_requests

```sql
CREATE TABLE IF NOT EXISTS aid_requests (
    request_id INT AUTO_INCREMENT PRIMARY KEY,
    citizen_id INT NOT NULL,
    request_type VARCHAR(80) NOT NULL,
    ward_no TINYINT UNSIGNED NOT NULL,
    people_count INT UNSIGNED NOT NULL,
    description VARCHAR(500) NULL,
    urgency ENUM('NORMAL', 'URGENT') NOT NULL DEFAULT 'NORMAL',
    status ENUM('PENDING', 'APPROVED', 'IN_PROGRESS', 'COMPLETED') NOT NULL DEFAULT 'PENDING',
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    coordinator_remark VARCHAR(500) NULL,
    CONSTRAINT fk_aid_request_citizen FOREIGN KEY (citizen_id) REFERENCES citizens (citizen_id),
    CONSTRAINT chk_aid_request_ward CHECK (ward_no BETWEEN 1 AND 13),
    CONSTRAINT chk_aid_people_count CHECK (people_count > 0),
    INDEX idx_aid_request_latest (citizen_id, submitted_at, request_id)
);
```

### shelters

```sql
CREATE TABLE IF NOT EXISTS shelters (
    shelter_id INT AUTO_INCREMENT PRIMARY KEY,
    shelter_name VARCHAR(150) NOT NULL,
    area VARCHAR(100) NULL,
    capacity INT NOT NULL,
    occupancy INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'Active'
);
```

### donations

```sql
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
);
```

### donation_allocations

```sql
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
);
```

### incidents

```sql
CREATE TABLE IF NOT EXISTS incidents (
    id INT AUTO_INCREMENT PRIMARY KEY,
    incident_type VARCHAR(80) NOT NULL,
    incident_date DATE NOT NULL,
    ward VARCHAR(50) NOT NULL,
    affected_families INT NOT NULL DEFAULT 0,
    affected_people INT NOT NULL DEFAULT 0,
    severity VARCHAR(20) NOT NULL
);
```

## 3. Feature Queries

### Choose demo (1) or real (0) citizens

```sql
SET @is_demo = 1;
```

### Pending aid requests

```sql
SELECT COUNT(*) AS pending_requests
FROM aid_requests r
JOIN citizens c ON r.citizen_id = c.citizen_id
WHERE UPPER(r.status) = 'PENDING' AND c.is_demo = @is_demo;
```

### Shelter space left

```sql
SELECT COALESCE(SUM(GREATEST(capacity - occupancy, 0)), 0) AS shelter_space_left
FROM shelters
WHERE UPPER(status) <> 'INACTIVE';
```

### Items distributed

```sql
SELECT COUNT(*) AS items_distributed
FROM donation_allocations a
JOIN donations d ON a.donation_id = d.donation_id
WHERE UPPER(a.allocation_status) = 'DISTRIBUTED'
  AND UPPER(d.donation_type) = 'GOODS'
  AND a.quantity > 0;
```

### Urgent requests

```sql
SELECT r.request_id, c.full_name AS requester, r.request_type AS aid_type, r.urgency AS priority
FROM aid_requests r
JOIN citizens c ON r.citizen_id = c.citizen_id
WHERE UPPER(r.urgency) = 'URGENT' AND c.is_demo = @is_demo
ORDER BY r.request_id DESC;
```

### Shelter status

```sql
SELECT shelter_name, area, occupancy, capacity,
       GREATEST(capacity - occupancy, 0) AS space_left,
       CASE WHEN UPPER(status) = 'INACTIVE' THEN 'Inactive'
            WHEN occupancy >= capacity THEN 'Full'
            WHEN occupancy * 100 / capacity >= 90 THEN 'Nearly Full'
            ELSE 'Available' END AS dashboard_status
FROM shelters
ORDER BY CASE WHEN UPPER(status) = 'INACTIVE' THEN 1 ELSE 0 END,
         occupancy / NULLIF(capacity, 0) DESC, shelter_name;
```

### Items distributed by ward

```sql
SELECT a.allocated_to AS ward, d.item_name, d.unit, SUM(a.quantity) AS total
FROM donation_allocations a
JOIN donations d ON a.donation_id = d.donation_id
WHERE UPPER(a.allocation_status) = 'DISTRIBUTED'
  AND UPPER(d.donation_type) = 'GOODS'
  AND a.quantity > 0
GROUP BY a.allocated_to, d.item_name, d.unit
ORDER BY a.allocated_to, d.item_name, d.unit;
```

### Check for an incident status column

```sql
SELECT COUNT(*) AS incidents_has_status
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'incidents' AND COLUMN_NAME = 'status';
```

The same queries are in `sql/dashboard_queries.sql`.

## 4. Notes

- `aid_requests` uses `citizen_id`, `request_type`, `ward_no` and `urgency`. If your database has an older `aid_requests` table with other columns, talk to the team before changing it.
- The Dashboard only reads data. It does not change any table.
