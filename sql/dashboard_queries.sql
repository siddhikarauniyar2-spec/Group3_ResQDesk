-- ResQDesk: Dashboard queries (same work as DashboardDaoImpl.java)
-- Safe to run: every query only reads data.
USE resqdesk_db;

-- 1 = demo citizens (what DashboardMain shows), 0 = real citizens
SET @is_demo = 1;

-- 1. Card: Pending Requests
SELECT COUNT(*) AS pending_requests
FROM aid_requests r
JOIN citizens c ON r.citizen_id = c.citizen_id
WHERE UPPER(r.status) = 'PENDING' AND c.is_demo = @is_demo;

-- 2. Card: Shelter Space Left (inactive shelters are not counted)
SELECT COALESCE(SUM(GREATEST(capacity - occupancy, 0)), 0) AS shelter_space_left
FROM shelters
WHERE UPPER(status) <> 'INACTIVE';

-- 3. Card: Items Distributed (completed goods, not cash)
SELECT COUNT(*) AS items_distributed
FROM donation_allocations a
JOIN donations d ON a.donation_id = d.donation_id
WHERE UPPER(a.allocation_status) = 'DISTRIBUTED'
  AND UPPER(d.donation_type) = 'GOODS'
  AND a.quantity > 0;

-- 4. Table: Urgent Aid Requests
SELECT r.request_id, c.full_name AS requester, r.request_type AS aid_type, r.urgency AS priority
FROM aid_requests r
JOIN citizens c ON r.citizen_id = c.citizen_id
WHERE UPPER(r.urgency) = 'URGENT' AND c.is_demo = @is_demo
ORDER BY r.request_id DESC;

-- 5. Table: Shelter Occupancy (fullest first, inactive last)
SELECT shelter_name, area, occupancy, capacity,
       GREATEST(capacity - occupancy, 0) AS space_left,
       CASE WHEN UPPER(status) = 'INACTIVE' THEN 'Inactive'
            WHEN occupancy >= capacity THEN 'Full'
            WHEN occupancy * 100 / capacity >= 90 THEN 'Nearly Full'
            ELSE 'Available' END AS dashboard_status
FROM shelters
ORDER BY CASE WHEN UPPER(status) = 'INACTIVE' THEN 1 ELSE 0 END,
         occupancy / NULLIF(capacity, 0) DESC, shelter_name;

-- 6. Click on Items Distributed: quantity by ward, item and unit
SELECT a.allocated_to AS ward, d.item_name, d.unit, SUM(a.quantity) AS total
FROM donation_allocations a
JOIN donations d ON a.donation_id = d.donation_id
WHERE UPPER(a.allocation_status) = 'DISTRIBUTED'
  AND UPPER(d.donation_type) = 'GOODS'
  AND a.quantity > 0
GROUP BY a.allocated_to, d.item_name, d.unit
ORDER BY a.allocated_to, d.item_name, d.unit;

-- 7. Check if a column exists (0 = the card shows "-")
SELECT COUNT(*) AS incidents_has_status
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'incidents' AND COLUMN_NAME = 'status';

-- ---------------------------------------------------------------
-- Not ready yet: these cards show "-" on the Dashboard.
-- ---------------------------------------------------------------

-- 8. Card: Active Incidents. The incidents table has no status column yet.
--    When the team adds it, remove "-- " from the next line.
-- SELECT COUNT(*) AS active_incidents FROM incidents WHERE UPPER(status) = 'ACTIVE';

-- 9. Card: Low-Stock Items. There is no inventory table yet.
-- 10. Card: Volunteers Assigned. The volunteers table does not store assignments yet.
