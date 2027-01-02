-- ResQDesk - Read-only verification
USE resqdesk_db;
SELECT VERSION() AS mysql_version;
SHOW CREATE TABLE users;
SHOW CREATE TABLE notifications;
SHOW INDEX FROM notifications;
SELECT CONSTRAINT_NAME, REFERENCED_TABLE_NAME, UPDATE_RULE, DELETE_RULE
FROM information_schema.REFERENTIAL_CONSTRAINTS
WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'notifications';
SELECT u.id AS user_id, u.role, COUNT(n.id) AS total_notifications,
       SUM(CASE WHEN n.is_read = 0 THEN 1 ELSE 0 END) AS unread_notifications,
       SUM(CASE WHEN n.is_read = 1 THEN 1 ELSE 0 END) AS read_notifications
FROM users u LEFT JOIN notifications n ON u.id = n.user_id
GROUP BY u.id, u.role ORDER BY u.id;
SELECT type, COUNT(*) AS total FROM notifications GROUP BY type ORDER BY type;
-- Unsupported types (review results).
SELECT id, user_id, type FROM notifications
WHERE type NOT IN ('REPORT','DISTRIBUTION','VOLUNTEER','SHELTER_ALMOST_FULL','AID_REQUEST','LOW_STOCK');
SELECT id, user_id, is_read FROM notifications WHERE is_read NOT IN (0,1);
SELECT n.id, n.user_id FROM notifications n LEFT JOIN users u ON n.user_id = u.id WHERE u.id IS NULL;
-- Repeated messages may be legitimate. Do not automatically delete them.
SELECT user_id, type, title, message, COUNT(*) AS occurrences
FROM notifications GROUP BY user_id, type, title, message HAVING COUNT(*) > 1;
