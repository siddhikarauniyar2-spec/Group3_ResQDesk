USE resqdesk_db;

SET @citizen_id = (SELECT citizen_id FROM citizens WHERE citizen_code = 'DEMO-CITIZEN');
SET @ward_no = (SELECT ward_no FROM citizens WHERE citizen_id = @citizen_id);
SET @is_demo = (SELECT is_demo FROM citizens WHERE citizen_id = @citizen_id);
SET @request_id = (SELECT request_id FROM aid_requests WHERE citizen_id = @citizen_id
                   ORDER BY submitted_at DESC, request_id DESC LIMIT 1);

SELECT * FROM citizens WHERE citizen_id = @citizen_id;

SELECT * FROM aid_requests
WHERE citizen_id = @citizen_id
ORDER BY submitted_at DESC, request_id DESC;

SELECT h.*
FROM aid_request_status_history h
JOIN aid_requests r ON r.request_id = h.request_id
WHERE r.citizen_id = @citizen_id AND r.request_id = @request_id
ORDER BY h.event_at, h.history_id;

SELECT a.*
FROM alerts a
WHERE a.is_demo = @is_demo
  AND (a.citizen_id = @citizen_id OR (a.citizen_id IS NULL AND a.is_demo = FALSE))
  AND (a.ward_no IS NULL OR a.ward_no = @ward_no)
  AND (a.expires_at IS NULL OR a.expires_at > NOW())
ORDER BY FIELD(a.severity, 'CRITICAL', 'WARNING', 'INFO'), a.created_at DESC, a.alert_id;

SELECT a.alert_id, a.title, a.message, n.read_at, n.created_at
FROM citizen_notifications n
JOIN alerts a ON n.alert_id = a.alert_id
WHERE n.citizen_id = @citizen_id
  AND a.is_demo = @is_demo
  AND (a.citizen_id = @citizen_id OR (a.citizen_id IS NULL AND a.is_demo = FALSE))
  AND (a.ward_no IS NULL OR a.ward_no = @ward_no)
  AND (a.expires_at IS NULL OR a.expires_at > NOW())
ORDER BY n.created_at DESC, n.alert_id DESC;

SELECT COUNT(*) AS unread
FROM citizen_notifications n
JOIN alerts a ON n.alert_id = a.alert_id
WHERE n.citizen_id = @citizen_id AND n.read_at IS NULL
  AND a.is_demo = @is_demo
  AND (a.citizen_id = @citizen_id OR (a.citizen_id IS NULL AND a.is_demo = FALSE))
  AND (a.ward_no IS NULL OR a.ward_no = @ward_no)
  AND (a.expires_at IS NULL OR a.expires_at > NOW());

SELECT * FROM emergency_contacts
WHERE is_active = TRUE AND verified_at IS NOT NULL
  AND (ward_no IS NULL OR ward_no = @ward_no)
ORDER BY COALESCE(display_order, 65535), category, service_name;

SELECT * FROM aid_requests
WHERE citizen_id = @citizen_id
  AND status = 'PENDING' AND urgency = 'URGENT' AND request_type = 'Water'
ORDER BY submitted_at DESC, request_id DESC;
