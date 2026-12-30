-- ResQDesk: Citizen Home queries (same work as CitizenHomeDaoImpl.java)
-- Safe to run: the queries only read data. The three that save are commented out.
USE resqdesk_db;

-- Change these values to test another citizen or request.
SET @citizen_id = (SELECT citizen_id FROM citizens WHERE citizen_code = 'DEMO-CITIZEN');
SET @ward_no = (SELECT ward_no FROM citizens WHERE citizen_id = @citizen_id);
SET @is_demo = (SELECT is_demo FROM citizens WHERE citizen_id = @citizen_id);
SET @request_id = (SELECT request_id FROM aid_requests WHERE citizen_id = @citizen_id
                   ORDER BY submitted_at DESC, request_id DESC LIMIT 1);

-- 1. Citizen profile (name, role and initials at the top)
SELECT * FROM citizens WHERE citizen_id = @citizen_id;

-- 2. All requests of this citizen (first row = My Latest Request)
SELECT * FROM aid_requests
WHERE citizen_id = @citizen_id
ORDER BY submitted_at DESC, request_id DESC;

-- 3. Status timeline of one request (View Details)
SELECT h.*
FROM aid_request_status_history h
JOIN aid_requests r ON r.request_id = h.request_id
WHERE r.citizen_id = @citizen_id AND r.request_id = @request_id
ORDER BY h.event_at, h.history_id;

-- 4. Alerts for this citizen (own ward, not expired)
SELECT a.*
FROM alerts a
WHERE a.is_demo = @is_demo
  AND (a.citizen_id = @citizen_id OR (a.citizen_id IS NULL AND a.is_demo = FALSE))
  AND (a.ward_no IS NULL OR a.ward_no = @ward_no)
  AND (a.expires_at IS NULL OR a.expires_at > NOW())
ORDER BY FIELD(a.severity, 'CRITICAL', 'WARNING', 'INFO'), a.created_at DESC, a.alert_id;

-- 5. Notifications (read_at is NULL when unread)
SELECT a.alert_id, a.title, a.message, n.read_at, n.created_at
FROM citizen_notifications n
JOIN alerts a ON n.alert_id = a.alert_id
WHERE n.citizen_id = @citizen_id
  AND a.is_demo = @is_demo
  AND (a.citizen_id = @citizen_id OR (a.citizen_id IS NULL AND a.is_demo = FALSE))
  AND (a.ward_no IS NULL OR a.ward_no = @ward_no)
  AND (a.expires_at IS NULL OR a.expires_at > NOW())
ORDER BY n.created_at DESC, n.alert_id DESC;

-- 6. Unread number on the bell
SELECT COUNT(*) AS unread
FROM citizen_notifications n
JOIN alerts a ON n.alert_id = a.alert_id
WHERE n.citizen_id = @citizen_id AND n.read_at IS NULL
  AND a.is_demo = @is_demo
  AND (a.citizen_id = @citizen_id OR (a.citizen_id IS NULL AND a.is_demo = FALSE))
  AND (a.ward_no IS NULL OR a.ward_no = @ward_no)
  AND (a.expires_at IS NULL OR a.expires_at > NOW());

-- 7. Emergency contacts (national and own ward)
SELECT * FROM emergency_contacts
WHERE is_active = TRUE AND verified_at IS NOT NULL
  AND (ward_no IS NULL OR ward_no = @ward_no)
ORDER BY COALESCE(display_order, 65535), category, service_name;

-- 8. Filters example: status, urgency and aid type
SELECT * FROM aid_requests
WHERE citizen_id = @citizen_id
  AND status = 'PENDING' AND urgency = 'URGENT' AND request_type = 'Water'
ORDER BY submitted_at DESC, request_id DESC;

-- ---------------------------------------------------------------
-- These CHANGE data. The app runs them; remove "-- " only to test.
-- ---------------------------------------------------------------

-- 9. Create notifications for new alerts
-- INSERT INTO citizen_notifications (citizen_id, alert_id)
-- SELECT @citizen_id, a.alert_id FROM alerts a
-- WHERE a.is_demo = @is_demo
--   AND (a.citizen_id = @citizen_id OR (a.citizen_id IS NULL AND a.is_demo = FALSE))
--   AND (a.ward_no IS NULL OR a.ward_no = @ward_no)
--   AND (a.expires_at IS NULL OR a.expires_at > NOW())
-- ON DUPLICATE KEY UPDATE read_at = citizen_notifications.read_at;

-- 10. Mark one notification as read (change 1 to the alert_id)
-- UPDATE citizen_notifications SET read_at = CURRENT_TIMESTAMP
-- WHERE citizen_id = @citizen_id AND alert_id = 1 AND read_at IS NULL;

-- 11. Mark all as read (the app also skips expired and other-ward alerts)
-- UPDATE citizen_notifications n JOIN alerts a ON n.alert_id = a.alert_id
-- SET n.read_at = CURRENT_TIMESTAMP
-- WHERE n.citizen_id = @citizen_id AND n.read_at IS NULL
--   AND a.is_demo = @is_demo
--   AND (a.citizen_id = @citizen_id OR (a.citizen_id IS NULL AND a.is_demo = FALSE))
--   AND (a.ward_no IS NULL OR a.ward_no = @ward_no)
--   AND (a.expires_at IS NULL OR a.expires_at > NOW());
