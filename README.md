# ResQDesk – Reports

Creates reports for a date range and ward, and prints or downloads them as PDF or CSV.

**Run this feature:** open `src/group_test_main/ReportMain.java` in NetBeans and choose **Run File**.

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

### volunteers

```sql
CREATE TABLE IF NOT EXISTS volunteers (
    volunteer_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL UNIQUE,
    phone VARCHAR(25) NULL,
    location VARCHAR(150) NULL
);
```

## 3. Feature Queries

### Choose the dates and ward (0 means all wards)

```sql
SET @from_date = '2026-10-01';
SET @to_date   = '2026-12-31';
SET @ward_no   = 0;
```

### Aid Requests

```sql
SELECT request_type,
       COUNT(*) AS requests,
       SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END) AS completed,
       SUM(CASE WHEN status = 'COMPLETED' THEN 0 ELSE 1 END) AS pending
FROM aid_requests
WHERE submitted_at >= @from_date
  AND submitted_at < DATE_ADD(@to_date, INTERVAL 1 DAY)
  AND (@ward_no = 0 OR ward_no = @ward_no)
GROUP BY request_type
ORDER BY request_type;
```

### Disaster Incidents

```sql
SELECT incident_type,
       COUNT(*) AS incidents,
       COALESCE(SUM(affected_families), 0) AS families,
       COALESCE(SUM(affected_people), 0) AS people
FROM incidents
WHERE incident_date BETWEEN @from_date AND @to_date
  AND (@ward_no = 0 OR ward = CONCAT('Ward ', @ward_no))
GROUP BY incident_type
ORDER BY incident_type;
```

### Resource Inventory & Low Stock

```sql
SELECT CONCAT(MIN(d.item_name), ' (', MIN(d.unit), ')') AS item,
       SUM(d.quantity) AS received,
       SUM(COALESCE(a.quantity, 0)) AS allocated,
       SUM(d.quantity - COALESCE(a.quantity, 0)) AS available
FROM donations d
LEFT JOIN (SELECT donation_id, SUM(quantity) AS quantity
           FROM donation_allocations
           WHERE allocation_date <= @to_date
           GROUP BY donation_id) a ON a.donation_id = d.donation_id
WHERE d.donation_type = 'Goods'
  AND d.donation_date <= @to_date
GROUP BY LOWER(TRIM(d.item_name)), LOWER(TRIM(d.unit))
ORDER BY item;
```

### Resource Allocation & Distribution

```sql
SELECT CASE WHEN MIN(d.donation_type) = 'Cash' THEN 'Cash (Rs.)'
            ELSE CONCAT(MIN(d.item_name), ' (', MIN(d.unit), ')') END AS item,
       SUM(COALESCE(a.quantity, a.cash_amount)) AS allocated,
       SUM(CASE WHEN a.allocation_status = 'DISTRIBUTED'
                THEN COALESCE(a.quantity, a.cash_amount) ELSE 0 END) AS distributed,
       SUM(CASE WHEN a.allocation_status = 'DISTRIBUTED'
                THEN 0 ELSE COALESCE(a.quantity, a.cash_amount) END) AS not_distributed
FROM donation_allocations a
JOIN donations d ON d.donation_id = a.donation_id
WHERE a.allocation_date BETWEEN @from_date AND @to_date
  AND (@ward_no = 0 OR a.allocated_to = CONCAT('Ward ', @ward_no))
GROUP BY d.donation_type, LOWER(TRIM(d.item_name)), LOWER(TRIM(d.unit))
ORDER BY item;
```

### Shelter Occupancy

```sql
SELECT shelter_name,
       capacity,
       occupancy,
       GREATEST(capacity - occupancy, 0) AS free_spaces
FROM shelters
WHERE UPPER(status) <> 'INACTIVE'
  AND (@ward_no = 0 OR area = CONCAT('Ward ', @ward_no))
ORDER BY shelter_name;
```

### Volunteer Assignments

```sql
SELECT COALESCE(NULLIF(TRIM(location), ''), 'Not given') AS place,
       COUNT(*) AS volunteers
FROM volunteers
WHERE (@ward_no = 0 OR location = CONCAT('Ward ', @ward_no))
GROUP BY place
ORDER BY place;
```

### Donations Summary

```sql
SELECT CASE WHEN MIN(donation_type) = 'Cash' THEN 'Cash (Rs.)'
            ELSE CONCAT(MIN(item_name), ' (', MIN(unit), ')') END AS item,
       COUNT(*) AS donations,
       SUM(COALESCE(quantity, cash_amount)) AS total_received,
       MAX(donation_date) AS last_donation
FROM donations
WHERE donation_date BETWEEN @from_date AND @to_date
GROUP BY donation_type, LOWER(TRIM(item_name)), LOWER(TRIM(unit))
ORDER BY item;
```

The same queries are in `sql/report_queries.sql`.

## 4. Notes

- `aid_requests` uses `citizen_id`, `request_type`, `ward_no` and `urgency`. If your database has an older `aid_requests` table with other columns, talk to the team before changing it.
- Reports only read data. They do not change any table.
