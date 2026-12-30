-- ResQDesk Dashboard: read-only shared-schema audit.
-- Dashboard uses the team's tables; this script does NOT create or seed them.
USE resqdesk_db;
SELECT TABLE_NAME, COLUMN_NAME, COLUMN_TYPE FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME IN
('incidents','aid_requests','citizens','inventory','shelters','volunteers',
 'donations','donation_allocations','notifications','users')
ORDER BY TABLE_NAME, ORDINAL_POSITION;