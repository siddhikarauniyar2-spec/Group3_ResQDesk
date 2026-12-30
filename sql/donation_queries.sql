-- ResQDesk: Donation queries (same work as DonationDaoImpl.java)
-- Safe to run: the queries only read data. The ones that save are commented out.
USE resqdesk_db;

-- Newest donation. Change this number to look at another donation.
SET @donation_id = (SELECT MAX(donation_id) FROM donations);

-- 1. Donor list (newest first)
SELECT donation_id, donor_name, donor_contact, donation_type, item_name, unit,
       quantity, cash_amount, donation_date, notes, created_at
FROM donations
ORDER BY donation_date DESC, donation_id DESC;

-- 2. All allocations to wards
SELECT allocation_id, donation_id, allocated_to, quantity, cash_amount,
       allocation_date, allocation_status, distributed_date, created_at
FROM donation_allocations
ORDER BY allocation_id;

-- 3. Received, allocated and left for every donation ("Allocated To" column)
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

-- 4. The three cards: received, fully distributed and remaining records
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

-- 5. Search and filter example: cash donations with a donor name like "a"
SELECT donation_id, donor_name, donor_contact, cash_amount, donation_date
FROM donations
WHERE donation_type = 'Cash' AND donor_name LIKE '%a%'
ORDER BY donation_date DESC, donation_id DESC;

-- 6. Waiting to be distributed (Mark Distributed list)
SELECT a.allocation_id, d.donor_name, a.allocated_to,
       COALESCE(d.item_name, 'Cash') AS item,
       COALESCE(a.quantity, a.cash_amount) AS amount,
       COALESCE(d.unit, 'NPR') AS unit
FROM donation_allocations a
JOIN donations d ON d.donation_id = a.donation_id
WHERE a.allocation_status = 'ALLOCATED'
ORDER BY a.allocation_id;

-- 7. Amount left in one donation (checked before allocating)
SELECT d.donation_id,
       COALESCE(d.quantity, d.cash_amount)
         - COALESCE((SELECT SUM(COALESCE(a.quantity, a.cash_amount))
                     FROM donation_allocations a
                     WHERE a.donation_id = d.donation_id), 0) AS amount_left
FROM donations d
WHERE d.donation_id = @donation_id;

-- ---------------------------------------------------------------
-- These CHANGE data. The app runs them; remove "-- " only to test.
-- ---------------------------------------------------------------

-- 8. Save a goods donation
-- INSERT INTO donations (donor_name, donation_type, item_name, unit, quantity, cash_amount, donation_date, notes, donor_contact)
-- VALUES ('Test Donor', 'Goods', 'Rice', 'kg', 50, NULL, CURDATE(), NULL, '9800000000');

-- 9. Save a cash donation
-- INSERT INTO donations (donor_name, donation_type, item_name, unit, quantity, cash_amount, donation_date, notes, donor_contact)
-- VALUES ('Test Donor', 'Cash', NULL, NULL, NULL, 1000, CURDATE(), NULL, '9800000000');

-- 10. Allocate cash from the donation just saved (LAST_INSERT_ID) to a ward
-- INSERT INTO donation_allocations (donation_id, allocated_to, quantity, cash_amount, allocation_date, allocation_status)
-- VALUES (LAST_INSERT_ID(), 'Ward 5', NULL, 1000, CURDATE(), 'ALLOCATED');

-- 11. Mark the allocation just saved as distributed
-- UPDATE donation_allocations
-- SET allocation_status = 'DISTRIBUTED', distributed_date = CURDATE()
-- WHERE allocation_id = LAST_INSERT_ID() AND allocation_status = 'ALLOCATED' AND allocation_date <= CURDATE();
