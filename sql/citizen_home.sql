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
