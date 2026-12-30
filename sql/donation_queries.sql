USE resqdesk_db;

SET @donation_id = (SELECT MAX(donation_id) FROM donations);

SELECT donation_id, donor_name, donor_contact, donation_type, item_name, unit,
       quantity, cash_amount, donation_date, notes, created_at
FROM donations
ORDER BY donation_date DESC, donation_id DESC;

SELECT allocation_id, donation_id, allocated_to, quantity, cash_amount,
       allocation_date, allocation_status, distributed_date, created_at
FROM donation_allocations
ORDER BY allocation_id;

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

SELECT donation_id, donor_name, donor_contact, cash_amount, donation_date
FROM donations
WHERE donation_type = 'Cash' AND donor_name LIKE '%a%'
ORDER BY donation_date DESC, donation_id DESC;

SELECT a.allocation_id, d.donor_name, a.allocated_to,
       COALESCE(d.item_name, 'Cash') AS item,
       COALESCE(a.quantity, a.cash_amount) AS amount,
       COALESCE(d.unit, 'NPR') AS unit
FROM donation_allocations a
JOIN donations d ON d.donation_id = a.donation_id
WHERE a.allocation_status = 'ALLOCATED'
ORDER BY a.allocation_id;

SELECT d.donation_id,
       COALESCE(d.quantity, d.cash_amount)
         - COALESCE((SELECT SUM(COALESCE(a.quantity, a.cash_amount))
                     FROM donation_allocations a
                     WHERE a.donation_id = d.donation_id), 0) AS amount_left
FROM donations d
WHERE d.donation_id = @donation_id;

SELECT * FROM donations;
