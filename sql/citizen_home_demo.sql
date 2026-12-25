-- OPTIONAL: synthetic classroom demonstration data only.
-- No real person, actual emergency, phone number, or payment information is included.
-- Rerunning this file will not duplicate the demo rows.
USE resqdesk_db;
START TRANSACTION;

INSERT INTO citizens (citizen_code, full_name, ward_no, is_demo)
SELECT 'DEMO-CITIZEN', 'Sita Rai (Demo)', 5, TRUE
WHERE NOT EXISTS (SELECT 1 FROM citizens WHERE citizen_code = 'DEMO-CITIZEN');

SET @demo_citizen := (
    SELECT citizen_id FROM citizens
    WHERE citizen_code = 'DEMO-CITIZEN' AND is_demo = TRUE
);

INSERT INTO aid_requests
    (citizen_id, request_type, ward_no, people_count, description, urgency, status, submitted_at)
SELECT @demo_citizen, 'Food Aid', 5, 120, 'Demo request for the classroom UI.', 'URGENT', 'PENDING', '2026-10-05 10:00:00'
WHERE @demo_citizen IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM aid_requests WHERE citizen_id = @demo_citizen AND submitted_at = '2026-10-05 10:00:00');

INSERT INTO aid_requests
    (citizen_id, request_type, ward_no, people_count, description, urgency, status, submitted_at)
SELECT @demo_citizen, 'Shelter', 5, 4, 'Demo completed request.', 'NORMAL', 'COMPLETED', '2026-10-03 09:00:00'
WHERE @demo_citizen IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM aid_requests WHERE citizen_id = @demo_citizen AND submitted_at = '2026-10-03 09:00:00');

SET @completed_request := (
    SELECT request_id FROM aid_requests
    WHERE citizen_id = @demo_citizen AND submitted_at = '2026-10-03 09:00:00'
    ORDER BY request_id LIMIT 1
);

INSERT INTO alerts (citizen_id, alert_type, severity, title, message, is_demo, created_at)
SELECT @demo_citizen, 'WEATHER', 'WARNING', 'Demo: Heavy rain expected tonight', 'Simulated weather alert; not a real forecast.', TRUE, NOW() - INTERVAL 1 HOUR
WHERE @demo_citizen IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM alerts WHERE citizen_id = @demo_citizen AND is_demo = TRUE AND alert_type = 'WEATHER');

INSERT INTO alerts (citizen_id, alert_type, severity, title, message, is_demo, created_at)
SELECT @demo_citizen, 'SHELTER', 'INFO', 'Demo: Community Hall has space', 'Simulated shelter update; no actual availability claim.', TRUE, NOW() - INTERVAL 1 HOUR
WHERE @demo_citizen IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM alerts WHERE citizen_id = @demo_citizen AND is_demo = TRUE AND alert_type = 'SHELTER');

INSERT INTO alerts (citizen_id, request_id, alert_type, severity, title, message, is_demo, created_at)
SELECT @demo_citizen, @completed_request, 'REQUEST', 'INFO',
       CONCAT('Demo: Request AR-', LPAD(@completed_request, GREATEST(3, CHAR_LENGTH(@completed_request)), '0'), ' completed'),
       'Simulated completed aid request.', TRUE, NOW() - INTERVAL 1 HOUR
WHERE @demo_citizen IS NOT NULL AND @completed_request IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM alerts WHERE citizen_id = @demo_citizen AND is_demo = TRUE AND alert_type = 'REQUEST');

INSERT INTO citizen_notifications (citizen_id, alert_id)
SELECT @demo_citizen, a.alert_id
FROM alerts a
WHERE a.citizen_id = @demo_citizen AND a.is_demo = TRUE
  AND NOT EXISTS (SELECT 1 FROM citizen_notifications n WHERE n.citizen_id = @demo_citizen AND n.alert_id = a.alert_id);

COMMIT;
