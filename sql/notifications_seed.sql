-- ResQDesk - Optional development seed data
-- Replace NULL with an existing test account's users.id.
-- Run sequentially, not concurrently. Existing read states are preserved.
USE resqdesk_db;
SET @recipient_id = NULL;
INSERT INTO notifications (user_id, type, title, message, is_read)
SELECT u.id, s.type, s.title, s.message, s.is_read
FROM users u
CROSS JOIN (
    SELECT 'LOW_STOCK' AS type, '[TEST] Low stock alert' AS title,
           'Rice is below the minimum stock level.' AS message, 0 AS is_read
    UNION ALL SELECT 'AID_REQUEST', '[TEST] New aid request',
           'A new aid request requires assistance.', 0
    UNION ALL SELECT 'SHELTER_ALMOST_FULL', '[TEST] Shelter almost full',
           'Community Hall is approaching maximum capacity.', 0
    UNION ALL SELECT 'VOLUNTEER', '[TEST] Volunteer notification',
           'A new volunteer activity has been recorded.', 0
    UNION ALL SELECT 'DISTRIBUTION', '[TEST] Distribution completed',
           'Food supplies have been distributed successfully.', 1
    UNION ALL SELECT 'REPORT', '[TEST] New incident report',
           'A new incident has been reported.', 1
) AS s
WHERE u.id = @recipient_id
AND NOT EXISTS (
    SELECT 1 FROM notifications n
    WHERE n.user_id = u.id AND n.type = s.type AND n.title = s.title
);
