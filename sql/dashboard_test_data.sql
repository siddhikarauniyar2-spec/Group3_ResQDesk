-- OPTIONAL sample rows for testing the dashboard.
-- Run it once. Do not run it if your tables already have real data.
USE resqdesk_db;

INSERT INTO incidents (incident_type, incident_date, ward, affected_families, affected_people, severity) VALUES
('Flood', '2026-12-20', 'Ward 5', 40, 180, 'High'),
('Landslide', '2026-12-21', 'Ward 2', 12, 55, 'Critical'),
('Fire', '2026-12-23', 'Ward 7', 3, 14, 'Medium');

INSERT INTO shelters (shelter_name, area, capacity, occupancy, status) VALUES
('Community Hall', 'Ward 5', 60, 58, 'Active'),
('Health Post Shelter', 'Ward 3', 80, 80, 'Active'),
('Central School Camp', 'Ward 2', 60, 42, 'Active'),
('Temple Courtyard', 'Ward 7', 50, 15, 'Active');

-- user_id 1 is the user that DashboardMain opens.
INSERT INTO notifications (user_id, type, title, message, is_read) VALUES
(1, 'LOW_STOCK', 'Low stock: Rice', 'Only 20 bags are left.', FALSE),
(1, 'SHELTER_ALMOST_FULL', 'Shelter almost full', 'Community Hall has 2 spaces left.', FALSE),
(1, 'AID_REQUEST', 'New aid request', 'Sita Rai asked for food.', FALSE),
(1, 'REPORT', 'Report ready', 'The weekly report is ready.', TRUE);

-- If this last part gives an "Unknown column" error, your aid_requests table is
-- the Citizen Home one. Skip it: the dashboard can read that table too.
INSERT INTO aid_requests (requester_name, email, location, aid_type, priority, description, status) VALUES
('Sita Rai', 'sita@example.com', 'Ward 5', 'Food', 'Urgent', 'Food for 6 people', 'Pending'),
('Hari Gurung', 'hari@example.com', 'Ward 2', 'Medicine', 'Urgent', 'Medicine for fever', 'Pending'),
('Gita Magar', 'gita@example.com', 'Ward 7', 'Water', 'Urgent', 'Clean water', 'Pending'),
('Rina Lama', 'rina@example.com', 'Ward 3', 'Shelter', 'Normal', 'Place to stay', 'Pending'),
('Bimal Thapa', 'bimal@example.com', 'Ward 1', 'Food', 'Urgent', 'Food for 4 people', 'Completed');
