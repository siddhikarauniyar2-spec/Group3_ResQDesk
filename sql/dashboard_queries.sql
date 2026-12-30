USE resqdesk_db;

SET @is_demo = 1;

SELECT COUNT(*) AS pending_requests
FROM aid_requests r
JOIN citizens c ON r.citizen_id = c.citizen_id
WHERE UPPER(r.status) = 'PENDING' AND c.is_demo = @is_demo;

SELECT COALESCE(SUM(GREATEST(capacity - occupancy, 0)), 0) AS shelter_space_left
FROM shelters
WHERE UPPER(status) <> 'INACTIVE';

SELECT COUNT(*) AS items_distributed
FROM donation_allocations a
JOIN donations d ON a.donation_id = d.donation_id
WHERE UPPER(a.allocation_status) = 'DISTRIBUTED'
  AND UPPER(d.donation_type) = 'GOODS'
  AND a.quantity > 0;

SELECT r.request_id, c.full_name AS requester, r.request_type AS aid_type, r.urgency AS priority
FROM aid_requests r
JOIN citizens c ON r.citizen_id = c.citizen_id
WHERE UPPER(r.urgency) = 'URGENT' AND c.is_demo = @is_demo
ORDER BY r.request_id DESC;

SELECT shelter_name, area, occupancy, capacity,
       GREATEST(capacity - occupancy, 0) AS space_left,
       CASE WHEN UPPER(status) = 'INACTIVE' THEN 'Inactive'
            WHEN occupancy >= capacity THEN 'Full'
            WHEN occupancy * 100 / capacity >= 90 THEN 'Nearly Full'
            ELSE 'Available' END AS dashboard_status
FROM shelters
ORDER BY CASE WHEN UPPER(status) = 'INACTIVE' THEN 1 ELSE 0 END,
         occupancy / NULLIF(capacity, 0) DESC, shelter_name;

SELECT a.allocated_to AS ward, d.item_name, d.unit, SUM(a.quantity) AS total
FROM donation_allocations a
JOIN donations d ON a.donation_id = d.donation_id
WHERE UPPER(a.allocation_status) = 'DISTRIBUTED'
  AND UPPER(d.donation_type) = 'GOODS'
  AND a.quantity > 0
GROUP BY a.allocated_to, d.item_name, d.unit
ORDER BY a.allocated_to, d.item_name, d.unit;

SELECT COUNT(*) AS incidents_has_status
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'incidents' AND COLUMN_NAME = 'status';
