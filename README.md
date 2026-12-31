# ResQDesk – Donation

Saves goods and cash donations, allocates them to wards and marks them as distributed.

**Run this feature:** open `src/group_test_main/DonationMain.java` in NetBeans and choose **Run File**.

## 1. Create Database

```sql
CREATE DATABASE IF NOT EXISTS resqdesk_db;

USE resqdesk_db;
```

## 2. Create Tables

Run the tables in this order. A table that already exists is not changed.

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

If an older `donations` table has no `donor_contact` column, run `sql/002_donor_contact.sql`.

## 3. Feature Queries

### Choose the donation

```sql
SET @donation_id = (SELECT MAX(donation_id) FROM donations);
```

### All donations

```sql
SELECT donation_id, donor_name, donor_contact, donation_type, item_name, unit,
       quantity, cash_amount, donation_date, notes, created_at
FROM donations
ORDER BY donation_date DESC, donation_id DESC;
```

### All allocations

```sql
SELECT allocation_id, donation_id, allocated_to, quantity, cash_amount,
       allocation_date, allocation_status, distributed_date, created_at
FROM donation_allocations
ORDER BY allocation_id;
```

### Donor list with the amount left

```sql
SELECT d.donation_id, d.donor_name,
       COALESCE(d.item_name, 'Cash') AS item,
       COALESCE(d.unit, 'NPR') AS unit,
       COALESCE(d.quantity, d.cash_amount) AS received,
       COALESCE(SUM(COALESCE(a.quantity, a.cash_amount)), 0) AS allocated,
       COALESCE(d.quantity, d.cash_amount)
         - COALESCE(SUM(COALESCE(a.quantity, a.cash_amount)), 0) AS amount_left,
       COALESCE(GROUP_CONCAT(DISTINCT a.allocated_to SEPARATOR ', '), 'Unallocated') AS allocated_to
FROM donations d
LEFT JOIN donation_allocations a ON a.donation_id = d.donation_id
GROUP BY d.donation_id
ORDER BY d.donation_date DESC, d.donation_id DESC;
```

### Summary cards

```sql
SELECT COUNT(*) AS received_records,
       COALESCE(SUM(t.distributed >= t.received), 0) AS distributed_records,
       COALESCE(SUM(t.distributed < t.received), 0) AS remaining_records
FROM (
    SELECT COALESCE(d.quantity, d.cash_amount) AS received,
           COALESCE(SUM(CASE WHEN a.allocation_status = 'DISTRIBUTED'
                             THEN COALESCE(a.quantity, a.cash_amount) END), 0) AS distributed
    FROM donations d
    LEFT JOIN donation_allocations a ON a.donation_id = d.donation_id
    GROUP BY d.donation_id
) t;
```

### Search and filter

```sql
SELECT donation_id, donor_name, donor_contact, cash_amount, donation_date
FROM donations
WHERE donation_type = 'Cash' AND donor_name LIKE '%a%'
ORDER BY donation_date DESC, donation_id DESC;
```

### Allocations ready to mark as distributed

```sql
SELECT a.allocation_id, d.donor_name, a.allocated_to,
       COALESCE(d.item_name, 'Cash') AS item,
       COALESCE(a.quantity, a.cash_amount) AS amount,
       COALESCE(d.unit, 'NPR') AS unit
FROM donation_allocations a
JOIN donations d ON d.donation_id = a.donation_id
WHERE a.allocation_status = 'ALLOCATED'
ORDER BY a.allocation_id;
```

### Amount left for one donation

```sql
SELECT d.donation_id,
       COALESCE(d.quantity, d.cash_amount)
         - COALESCE((SELECT SUM(COALESCE(a.quantity, a.cash_amount))
                     FROM donation_allocations a
                     WHERE a.donation_id = d.donation_id), 0) AS amount_left
FROM donations d
WHERE d.donation_id = @donation_id;
```

### Display all donations

```sql
SELECT * FROM donations;
```

The same queries are in `sql/donation_queries.sql`.
