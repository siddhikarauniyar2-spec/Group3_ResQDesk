-- Citizen Homepage enhancement: status history, ward-specific alerts, and alert expiry.
-- MySQL 8.0.29+ (tested on 8.0.46). Safe additive migration; no existing data removed.
USE resqdesk_db;

SET @has_column := (SELECT COUNT(*) FROM information_schema.COLUMNS
 WHERE TABLE_SCHEMA='resqdesk_db' AND TABLE_NAME='aid_requests' AND COLUMN_NAME='coordinator_remark');
SET @ddl := IF(@has_column=0, 'ALTER TABLE aid_requests ADD COLUMN coordinator_remark VARCHAR(500) NULL', 'SELECT 1');
PREPARE enhancement_stmt FROM @ddl;
EXECUTE enhancement_stmt;
DEALLOCATE PREPARE enhancement_stmt;

SET @has_column := (SELECT COUNT(*) FROM information_schema.COLUMNS
 WHERE TABLE_SCHEMA='resqdesk_db' AND TABLE_NAME='alerts' AND COLUMN_NAME='ward_no');
SET @ddl := IF(@has_column=0, 'ALTER TABLE alerts ADD COLUMN ward_no TINYINT UNSIGNED NULL, ADD CONSTRAINT chk_alert_ward CHECK (ward_no IS NULL OR ward_no BETWEEN 1 AND 13)', 'SELECT 1');
PREPARE enhancement_stmt FROM @ddl;
EXECUTE enhancement_stmt;
DEALLOCATE PREPARE enhancement_stmt;

SET @has_column := (SELECT COUNT(*) FROM information_schema.COLUMNS
 WHERE TABLE_SCHEMA='resqdesk_db' AND TABLE_NAME='alerts' AND COLUMN_NAME='expires_at');
SET @ddl := IF(@has_column=0, 'ALTER TABLE alerts ADD COLUMN expires_at DATETIME NULL', 'SELECT 1');
PREPARE enhancement_stmt FROM @ddl;
EXECUTE enhancement_stmt;
DEALLOCATE PREPARE enhancement_stmt;

CREATE TABLE IF NOT EXISTS aid_request_status_history (
    history_id INT AUTO_INCREMENT PRIMARY KEY,
    request_id INT NOT NULL,
    event_type ENUM('SUBMITTED','STATUS_CHANGED','REMARK_UPDATED','STATUS_SNAPSHOT') NOT NULL,
    status ENUM('PENDING','APPROVED','IN_PROGRESS','COMPLETED') NULL,
    event_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    remark VARCHAR(500) NULL,
    CONSTRAINT fk_aid_history_request FOREIGN KEY (request_id) REFERENCES aid_requests(request_id),
    INDEX idx_aid_history_request (request_id, event_at, history_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Future request inserts/status updates create real history automatically.
DELIMITER $$
CREATE TRIGGER IF NOT EXISTS trg_aid_request_history_insert
AFTER INSERT ON aid_requests
FOR EACH ROW
BEGIN
    INSERT INTO aid_request_status_history (request_id,event_type,status,event_at,remark)
    VALUES (NEW.request_id,'SUBMITTED',IF(NEW.status='PENDING','PENDING',NULL),NEW.submitted_at,NULL);
    IF NEW.status <> 'PENDING' THEN
        INSERT INTO aid_request_status_history (request_id,event_type,status,event_at,remark)
        VALUES (NEW.request_id,'STATUS_SNAPSHOT',NEW.status,NOW(),NEW.coordinator_remark);
    END IF;
END$$

CREATE TRIGGER IF NOT EXISTS trg_aid_request_history_update
AFTER UPDATE ON aid_requests
FOR EACH ROW
BEGIN
    IF NOT (NEW.status <=> OLD.status) THEN
        INSERT INTO aid_request_status_history (request_id,event_type,status,event_at,remark)
        VALUES (NEW.request_id,'STATUS_CHANGED',NEW.status,NOW(),NEW.coordinator_remark);
    ELSEIF NOT (NEW.coordinator_remark <=> OLD.coordinator_remark) THEN
        INSERT INTO aid_request_status_history (request_id,event_type,status,event_at,remark)
        VALUES (NEW.request_id,'REMARK_UPDATED',NEW.status,NOW(),NEW.coordinator_remark);
    END IF;
END$$
DELIMITER ;

START TRANSACTION;

-- Existing rows: submission timestamp is known, but historical transition timestamps
-- were not recorded. Preserve the current status as a dated snapshot, not invented history.
INSERT INTO aid_request_status_history (request_id,event_type,status,event_at,remark)
SELECT r.request_id,'SUBMITTED',NULL,r.submitted_at,'Original submission recorded; earlier status history was not available.'
FROM aid_requests r
WHERE NOT EXISTS (SELECT 1 FROM aid_request_status_history h WHERE h.request_id=r.request_id AND h.event_type='SUBMITTED');

INSERT INTO aid_request_status_history (request_id,event_type,status,event_at,remark)
SELECT r.request_id,'STATUS_SNAPSHOT',r.status,NOW(),r.coordinator_remark
FROM aid_requests r
WHERE NOT EXISTS (SELECT 1 FROM aid_request_status_history h WHERE h.request_id=r.request_id AND h.status IS NOT NULL);

-- Demonstration alerts only. Assign original Figma weather/shelter examples to Ward 5.
UPDATE alerts a JOIN citizens c ON a.citizen_id=c.citizen_id
SET a.ward_no=5
WHERE c.citizen_code='DEMO-CITIZEN' AND c.is_demo=TRUE AND a.is_demo=TRUE
  AND a.ward_no IS NULL AND a.alert_type IN ('WEATHER','SHELTER');

-- A second ward example lets the student test profile ward filtering safely.
INSERT INTO alerts (citizen_id,alert_type,severity,title,message,is_demo,ward_no)
SELECT c.citizen_id,'SHELTER','INFO','Demo: Ward 6 shelter update',
       'Classroom simulation only; no real shelter availability is claimed.',TRUE,6
FROM citizens c
WHERE c.citizen_code='DEMO-CITIZEN' AND c.is_demo=TRUE
  AND NOT EXISTS(SELECT 1 FROM alerts a WHERE a.citizen_id=c.citizen_id AND a.is_demo=TRUE AND a.ward_no=6 AND a.title='Demo: Ward 6 shelter update');

COMMIT;
