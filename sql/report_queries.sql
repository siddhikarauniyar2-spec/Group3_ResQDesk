-- ResQDesk Reports: one query for each report type.
-- Same queries as ReportDaoImpl. They only read data; they change nothing.
USE resqdesk_db;

SET @from_date = '2026-10-01';
SET @to_date   = '2026-12-31';
SET @ward_no   = 0;   -- 0 = all wards, or 1 to 13

-- 1. Aid Requests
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

-- 2. Disaster Incidents
SELECT incident_type,
       COUNT(*) AS incidents,
       COALESCE(SUM(affected_families), 0) AS families,
       COALESCE(SUM(affected_people), 0) AS people
FROM incidents
WHERE incident_date BETWEEN @from_date AND @to_date
  AND (@ward_no = 0 OR ward = CONCAT('Ward ', @ward_no))
GROUP BY incident_type
ORDER BY incident_type;

-- 3. Resource Inventory (donated minus allocated)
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

-- 4. Resource Allocation & Distribution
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

-- 5. Shelter Occupancy
SELECT shelter_name,
       capacity,
       occupancy,
       GREATEST(capacity - occupancy, 0) AS free_spaces
FROM shelters
WHERE UPPER(status) <> 'INACTIVE'
  AND (@ward_no = 0 OR area = CONCAT('Ward ', @ward_no))
ORDER BY shelter_name;

-- 6. Volunteers by location
SELECT COALESCE(NULLIF(TRIM(location), ''), 'Not given') AS place,
       COUNT(*) AS volunteers
FROM volunteers
WHERE (@ward_no = 0 OR location = CONCAT('Ward ', @ward_no))
GROUP BY place
ORDER BY place;

-- 7. Donations Summary
SELECT CASE WHEN MIN(donation_type) = 'Cash' THEN 'Cash (Rs.)'
            ELSE CONCAT(MIN(item_name), ' (', MIN(unit), ')') END AS item,
       COUNT(*) AS donations,
       SUM(COALESCE(quantity, cash_amount)) AS total_received,
       MAX(donation_date) AS last_donation
FROM donations
WHERE donation_date BETWEEN @from_date AND @to_date
GROUP BY donation_type, LOWER(TRIM(item_name)), LOWER(TRIM(unit))
ORDER BY item;
