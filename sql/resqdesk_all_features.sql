-- ================================================================
-- ResQDesk complete SQL setup: Donations + Citizen Homepage
-- Shared database: resqdesk_db
-- Includes all currently implemented database features.
-- Does not delete any data or recreate donations_legacy (a backup).
-- If a teammate still has the old donations table with item_amount,
-- inspect/migrate that legacy schema before running the application.
-- The final section contains OPTIONAL classroom-only demo records.
-- No real donor records or passwords are included.
-- ================================================================

-- SECTION 1: Donations and distribution
-- Shared ResQDesk Donation schema (fresh tables only).
-- If either Donation table already exists, inspect and migrate it; never DROP the team database.
CREATE DATABASE IF NOT EXISTS resqdesk_db
CHARACTER SET utf8mb4;
USE resqdesk_db;

CREATE TABLE IF NOT EXISTS donations (
    donation_id INT AUTO_INCREMENT PRIMARY KEY,
    donor_name VARCHAR(150) NOT NULL,
    donor_contact VARCHAR(10) NULL,
    donation_type ENUM('Goods', 'Cash') NOT NULL,
    item_name VARCHAR(150),
    unit VARCHAR(30),
    quantity DECIMAL(14,3),
    cash_amount DECIMAL(14,2),
    donation_date DATE NOT NULL,
    notes VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_donation_value CHECK (
        (donation_type = 'Cash'
         AND cash_amount IS NOT NULL AND cash_amount > 0
         AND quantity IS NULL
         AND item_name IS NULL AND unit IS NULL)
        OR
        (donation_type = 'Goods'
         AND item_name IS NOT NULL
         AND unit IS NOT NULL
         AND quantity IS NOT NULL AND quantity > 0
         AND cash_amount IS NULL)
    )
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS donation_allocations (
    allocation_id INT AUTO_INCREMENT PRIMARY KEY,
    donation_id INT NOT NULL,
    allocated_to VARCHAR(150) NOT NULL,
    quantity DECIMAL(14,3),
    cash_amount DECIMAL(14,2),
    allocation_date DATE NOT NULL,
    allocation_status ENUM('ALLOCATED', 'DISTRIBUTED')
        NOT NULL DEFAULT 'ALLOCATED',
    distributed_date DATE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_donation_allocation
        FOREIGN KEY (donation_id)
        REFERENCES donations(donation_id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_allocation_value CHECK (
        (quantity IS NOT NULL AND quantity > 0
         AND cash_amount IS NULL)
        OR
        (cash_amount IS NOT NULL AND cash_amount > 0
         AND quantity IS NULL)
    )
) ENGINE=InnoDB;

SHOW TABLES;
DESCRIBE donations;
DESCRIBE donation_allocations;

-- SECTION 2: Donor contact upgrade
-- Run on existing ResQDesk databases. Existing donor rows remain unchanged.
USE resqdesk_db;
SET @has_contact = (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = 'resqdesk_db'
      AND TABLE_NAME = 'donations'
      AND COLUMN_NAME = 'donor_contact'
);
SET @ddl = IF(@has_contact = 0,
    'ALTER TABLE donations ADD COLUMN donor_contact VARCHAR(10) NULL AFTER donor_name',
    'SELECT "donor_contact already exists" AS result');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
DESCRIBE donations;

-- SECTION 3: Citizen Homepage tables
-- ResQDesk: Citizen Homepage tables (MySQL 8.0).
-- Safe to run on a new or existing resqdesk_db; no DROP or DELETE commands.
-- Keep donations and the other modules' existing records intact.
CREATE DATABASE IF NOT EXISTS resqdesk_db
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE resqdesk_db;

CREATE TABLE IF NOT EXISTS citizens (
    citizen_id INT AUTO_INCREMENT PRIMARY KEY,
    citizen_code VARCHAR(32) NOT NULL UNIQUE,
    full_name VARCHAR(150) NOT NULL,
    contact_number VARCHAR(25) NULL,
    email VARCHAR(150) NULL,
    ward_no TINYINT UNSIGNED NULL,
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_citizen_ward CHECK (ward_no IS NULL OR ward_no BETWEEN 1 AND 13)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS aid_requests (
    request_id INT AUTO_INCREMENT PRIMARY KEY,
    citizen_id INT NOT NULL,
    request_type VARCHAR(80) NOT NULL,
    ward_no TINYINT UNSIGNED NOT NULL,
    people_count INT UNSIGNED NOT NULL,
    description VARCHAR(500) NULL,
    urgency ENUM('NORMAL','URGENT') NOT NULL DEFAULT 'NORMAL',
    status ENUM('PENDING','APPROVED','IN_PROGRESS','COMPLETED') NOT NULL DEFAULT 'PENDING',
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_aid_request_citizen FOREIGN KEY (citizen_id) REFERENCES citizens(citizen_id),
    CONSTRAINT chk_aid_request_ward CHECK (ward_no BETWEEN 1 AND 13),
    CONSTRAINT chk_aid_people_count CHECK (people_count > 0),
    INDEX idx_aid_request_latest (citizen_id, submitted_at, request_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- A NULL citizen_id means a public alert; a non-NULL value means a specific citizen.
-- Demo alerts are always assigned only to the demo citizen, never to the public.
CREATE TABLE IF NOT EXISTS alerts (
    alert_id INT AUTO_INCREMENT PRIMARY KEY,
    citizen_id INT NULL,
    request_id INT NULL,
    alert_type ENUM('WEATHER','SHELTER','REQUEST','GENERAL') NOT NULL DEFAULT 'GENERAL',
    severity ENUM('INFO','WARNING','CRITICAL') NOT NULL DEFAULT 'INFO',
    title VARCHAR(150) NOT NULL,
    message VARCHAR(500) NULL,
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_alert_citizen FOREIGN KEY (citizen_id) REFERENCES citizens(citizen_id),
    CONSTRAINT fk_alert_request FOREIGN KEY (request_id) REFERENCES aid_requests(request_id),
    CONSTRAINT chk_alert_demo_scope CHECK (is_demo = FALSE OR citizen_id IS NOT NULL),
    INDEX idx_alert_citizen_date (citizen_id, created_at, alert_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Read/unread status is per citizen, including notifications for public alerts.
CREATE TABLE IF NOT EXISTS citizen_notifications (
    citizen_id INT NOT NULL,
    alert_id INT NOT NULL,
    read_at TIMESTAMP NULL DEFAULT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (citizen_id, alert_id),
    CONSTRAINT fk_notification_citizen FOREIGN KEY (citizen_id) REFERENCES citizens(citizen_id),
    CONSTRAINT fk_notification_alert FOREIGN KEY (alert_id) REFERENCES alerts(alert_id),
    INDEX idx_notification_unread (citizen_id, read_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Enter only verified emergency contact details. No example phone numbers are seeded.
CREATE TABLE IF NOT EXISTS emergency_contacts (
    contact_id INT AUTO_INCREMENT PRIMARY KEY,
    service_name VARCHAR(100) NOT NULL,
    category VARCHAR(60) NOT NULL,
    phone_number VARCHAR(25) NOT NULL,
    ward_no TINYINT UNSIGNED NULL,
    verified_at DATETIME NULL,
    source_url VARCHAR(500) NULL,
    service_note VARCHAR(300) NULL,
    display_order SMALLINT UNSIGNED NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_emergency_ward CHECK (ward_no IS NULL OR ward_no BETWEEN 1 AND 13),
    INDEX idx_emergency_active (is_active, ward_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Use the citizens table for the citizen profile; do not store login passwords here.
-- Display aid reference in Java as String.format("AR-%03d", request_id).

-- SECTION 4: Optional Citizen demo records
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

-- SECTION 5: Verified emergency contacts
-- ResQDesk emergency contacts: source-checked on 2026-12-24.
-- 15 active numbers, and one retired entry (1149). Never dial to test.
-- Additive schema upgrade; no existing contact or donation records are deleted.
USE resqdesk_db;

SET @has_column := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='resqdesk_db' AND TABLE_NAME='emergency_contacts' AND COLUMN_NAME='source_url');
SET @ddl := IF(@has_column=0, 'ALTER TABLE emergency_contacts ADD COLUMN source_url VARCHAR(500) NULL', 'SELECT 1');
PREPARE contact_update FROM @ddl;
EXECUTE contact_update;
DEALLOCATE PREPARE contact_update;

SET @has_column := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='resqdesk_db' AND TABLE_NAME='emergency_contacts' AND COLUMN_NAME='service_note');
SET @ddl := IF(@has_column=0, 'ALTER TABLE emergency_contacts ADD COLUMN service_note VARCHAR(300) NULL', 'SELECT 1');
PREPARE contact_update FROM @ddl;
EXECUTE contact_update;
DEALLOCATE PREPARE contact_update;

SET @has_column := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='resqdesk_db' AND TABLE_NAME='emergency_contacts' AND COLUMN_NAME='display_order');
SET @ddl := IF(@has_column=0, 'ALTER TABLE emergency_contacts ADD COLUMN display_order SMALLINT UNSIGNED NULL', 'SELECT 1');
PREPARE contact_update FROM @ddl;
EXECUTE contact_update;
DEALLOCATE PREPARE contact_update;

START TRANSACTION;
INSERT INTO emergency_contacts (service_name, category, phone_number, ward_no, verified_at, is_active, source_url, service_note, display_order)
SELECT 'Nepal Police', 'Police', '100', NULL, NOW(), TRUE, 'https://www.nepalpolice.gov.np/ne/tourist-police/', 'Police emergency assistance.', 1
WHERE NOT EXISTS (SELECT 1 FROM emergency_contacts WHERE ward_no IS NULL AND phone_number='100');

INSERT INTO emergency_contacts (service_name, category, phone_number, ward_no, verified_at, is_active, source_url, service_note, display_order)
SELECT 'Fire Brigade', 'Fire and rescue', '101', NULL, NOW(), TRUE, 'https://kathmandu.gov.np/en/contact', 'Fire and rescue; coverage depends on local services.', 2
WHERE NOT EXISTS (SELECT 1 FROM emergency_contacts WHERE ward_no IS NULL AND phone_number='101');

INSERT INTO emergency_contacts (service_name, category, phone_number, ward_no, verified_at, is_active, source_url, service_note, display_order)
SELECT 'Ambulance', 'Medical emergency', '102', NULL, NOW(), TRUE, 'https://heoc.mohp.gov.np/incidents/user-manual', 'Ambulance assistance; local availability may vary.', 3
WHERE NOT EXISTS (SELECT 1 FROM emergency_contacts WHERE ward_no IS NULL AND phone_number='102');

INSERT INTO emergency_contacts (service_name, category, phone_number, ward_no, verified_at, is_active, source_url, service_note, display_order)
SELECT 'Traffic Police', 'Traffic emergency', '103', NULL, NOW(), TRUE, 'https://www.nepalpolice.gov.np/ne/tourist-police/', 'Traffic and road emergency assistance.', 4
WHERE NOT EXISTS (SELECT 1 FROM emergency_contacts WHERE ward_no IS NULL AND phone_number='103');

INSERT INTO emergency_contacts (service_name, category, phone_number, ward_no, verified_at, is_active, source_url, service_note, display_order)
SELECT 'National Disaster Emergency Helpline (NEOC)', 'Disaster response', '1234', NULL, NOW(), TRUE, 'https://ndrrma.gov.np/en/contacts', 'Official disaster hotline; replaces the former 1149 number.', 5
WHERE NOT EXISTS (SELECT 1 FROM emergency_contacts WHERE ward_no IS NULL AND phone_number='1234');

INSERT INTO emergency_contacts (service_name, category, phone_number, ward_no, verified_at, is_active, source_url, service_note, display_order)
SELECT 'Armed Police Force (APF)', 'Rescue and security', '1114', NULL, NOW(), TRUE, 'https://bharna.apf.gov.np/contact_us', 'Public APF hotline.', 7
WHERE NOT EXISTS (SELECT 1 FROM emergency_contacts WHERE ward_no IS NULL AND phone_number='1114');

INSERT INTO emergency_contacts (service_name, category, phone_number, ward_no, verified_at, is_active, source_url, service_note, display_order)
SELECT 'Nepal Army Search & Rescue', 'Search and rescue', '1191', NULL, NOW(), TRUE, 'https://www.ncell.com.np/en/individual/emergency-services-information', 'Listed by Ncell as Nepal Army search and rescue relief; network availability may vary.', 8
WHERE NOT EXISTS (SELECT 1 FROM emergency_contacts WHERE ward_no IS NULL AND phone_number='1191');

INSERT INTO emergency_contacts (service_name, category, phone_number, ward_no, verified_at, is_active, source_url, service_note, display_order)
SELECT 'Ministry of Home Affairs', 'Government information', '1112', NULL, NOW(), TRUE, 'https://www.moha.gov.np/en/contact', 'Ministry toll-free contact; not a substitute for police or ambulance dispatch.', 9
WHERE NOT EXISTS (SELECT 1 FROM emergency_contacts WHERE ward_no IS NULL AND phone_number='1112');

INSERT INTO emergency_contacts (service_name, category, phone_number, ward_no, verified_at, is_active, source_url, service_note, display_order)
SELECT 'Nepal Red Cross Society', 'Humanitarian information', '1130', NULL, NOW(), TRUE, 'https://website-api.nrcs.org/media/resources/Rasuwa_Flood_Response_Success_Story.pdf', 'Sun-Fri, 07:00-19:00 Nepal time; information, relief feedback and referrals.', 10
WHERE NOT EXISTS (SELECT 1 FROM emergency_contacts WHERE ward_no IS NULL AND phone_number='1130');

INSERT INTO emergency_contacts (service_name, category, phone_number, ward_no, verified_at, is_active, source_url, service_note, display_order)
SELECT 'Child Helpline', 'Child protection', '1098', NULL, NOW(), TRUE, 'https://ncrc.gov.np/pages/child-helpline-service--toll-free-phone-number/', 'Support for children at risk.', 11
WHERE NOT EXISTS (SELECT 1 FROM emergency_contacts WHERE ward_no IS NULL AND phone_number='1098');

INSERT INTO emergency_contacts (service_name, category, phone_number, ward_no, verified_at, is_active, source_url, service_note, display_order)
SELECT 'Missing Children Helpline', 'Child protection', '104', NULL, NOW(), TRUE, 'https://ncrc.gov.np/pages/children-s-helpline--toll-free-number-104-/', 'Missing child reports and child protection.', 12
WHERE NOT EXISTS (SELECT 1 FROM emergency_contacts WHERE ward_no IS NULL AND phone_number='104');

INSERT INTO emergency_contacts (service_name, category, phone_number, ward_no, verified_at, is_active, source_url, service_note, display_order)
SELECT 'Women Helpline', 'Gender-based violence', '1145', NULL, NOW(), TRUE, 'https://www.nwchelpline.gov.np/', 'National Women Commission violence support hotline (24/7).', 13
WHERE NOT EXISTS (SELECT 1 FROM emergency_contacts WHERE ward_no IS NULL AND phone_number='1145');

INSERT INTO emergency_contacts (service_name, category, phone_number, ward_no, verified_at, is_active, source_url, service_note, display_order)
SELECT 'Tourist Police', 'Tourist assistance', '1144', NULL, NOW(), TRUE, 'https://ntb.gov.np/plan-your-trip/before-you-come/tourist-police', 'Tourist Police toll-free assistance.', 14
WHERE NOT EXISTS (SELECT 1 FROM emergency_contacts WHERE ward_no IS NULL AND phone_number='1144');

INSERT INTO emergency_contacts (service_name, category, phone_number, ward_no, verified_at, is_active, source_url, service_note, display_order)
SELECT 'Health Information / HEOC', 'Health information', '1115', NULL, NOW(), TRUE, 'https://heoc.mohp.gov.np/incidents/user-manual', 'Health emergency information and coordination; ambulance number is 102.', 15
WHERE NOT EXISTS (SELECT 1 FROM emergency_contacts WHERE ward_no IS NULL AND phone_number='1115');

INSERT INTO emergency_contacts (service_name, category, phone_number, ward_no, verified_at, is_active, source_url, service_note, display_order)
SELECT 'National Suicide Prevention Helpline', 'Mental health crisis', '1166', NULL, NOW(), TRUE, 'https://www.mhl.gov.np/pages/hotline-3/', 'Mental health crisis and suicide prevention support.', 16
WHERE NOT EXISTS (SELECT 1 FROM emergency_contacts WHERE ward_no IS NULL AND phone_number='1166');

-- NDRRMA announced replacement of 1149 by 1234 in July 2026.
-- Keep the previous number inactive so it cannot be selected for calling.
INSERT INTO emergency_contacts (service_name, category, phone_number, ward_no, verified_at, is_active, source_url, service_note, display_order)
SELECT 'Former disaster hotline (retired)', 'Disaster response', '1149', NULL, NOW(), FALSE,
'https://ndrrma.gov.np/np/news/224', 'Replaced by the official 1234 hotline. Use 1234.', 6
WHERE NOT EXISTS (SELECT 1 FROM emergency_contacts WHERE ward_no IS NULL AND phone_number='1149');
UPDATE emergency_contacts
SET is_active=FALSE, service_name='Former disaster hotline (retired)',
    source_url='https://ndrrma.gov.np/np/news/224',
    service_note='Replaced by the official 1234 hotline. Use 1234.', display_order=6
WHERE ward_no IS NULL AND phone_number='1149';
COMMIT;

-- SECTION 6: Request timeline and ward alerts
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

-- SECTION 7: View completed schema
USE resqdesk_db;
SHOW TABLES;
