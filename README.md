# ResQDesk – Citizen Home

Shows a citizen the latest aid request, alerts, notifications and emergency contacts.

**Run this feature:** open `src/group_test_main/CitizenHomeMain.java` in NetBeans and choose **Run File**.

## 1. Create Database

```sql
CREATE DATABASE IF NOT EXISTS resqdesk_db;

USE resqdesk_db;
```

## 2. Create Tables

Run the tables in this order. A table that already exists is not changed.

### citizens

```sql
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
);
```

### aid_requests

```sql
CREATE TABLE IF NOT EXISTS aid_requests (
    request_id INT AUTO_INCREMENT PRIMARY KEY,
    citizen_id INT NOT NULL,
    request_type VARCHAR(80) NOT NULL,
    ward_no TINYINT UNSIGNED NOT NULL,
    people_count INT UNSIGNED NOT NULL,
    description VARCHAR(500) NULL,
    urgency ENUM('NORMAL', 'URGENT') NOT NULL DEFAULT 'NORMAL',
    status ENUM('PENDING', 'APPROVED', 'IN_PROGRESS', 'COMPLETED') NOT NULL DEFAULT 'PENDING',
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    coordinator_remark VARCHAR(500) NULL,
    CONSTRAINT fk_aid_request_citizen FOREIGN KEY (citizen_id) REFERENCES citizens (citizen_id),
    CONSTRAINT chk_aid_request_ward CHECK (ward_no BETWEEN 1 AND 13),
    CONSTRAINT chk_aid_people_count CHECK (people_count > 0),
    INDEX idx_aid_request_latest (citizen_id, submitted_at, request_id)
);
```

### aid_request_status_history

```sql
CREATE TABLE IF NOT EXISTS aid_request_status_history (
    history_id INT AUTO_INCREMENT PRIMARY KEY,
    request_id INT NOT NULL,
    event_type ENUM('SUBMITTED', 'STATUS_CHANGED', 'REMARK_UPDATED', 'STATUS_SNAPSHOT') NOT NULL,
    status ENUM('PENDING', 'APPROVED', 'IN_PROGRESS', 'COMPLETED') NULL,
    event_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    remark VARCHAR(500) NULL,
    CONSTRAINT fk_aid_history_request FOREIGN KEY (request_id) REFERENCES aid_requests (request_id),
    INDEX idx_aid_history_request (request_id, event_at, history_id)
);
```

### alerts

```sql
CREATE TABLE IF NOT EXISTS alerts (
    alert_id INT AUTO_INCREMENT PRIMARY KEY,
    citizen_id INT NULL,
    request_id INT NULL,
    alert_type ENUM('WEATHER', 'SHELTER', 'REQUEST', 'GENERAL') NOT NULL DEFAULT 'GENERAL',
    severity ENUM('INFO', 'WARNING', 'CRITICAL') NOT NULL DEFAULT 'INFO',
    title VARCHAR(150) NOT NULL,
    message VARCHAR(500) NULL,
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ward_no TINYINT UNSIGNED NULL,
    expires_at DATETIME NULL,
    CONSTRAINT fk_alert_citizen FOREIGN KEY (citizen_id) REFERENCES citizens (citizen_id),
    CONSTRAINT fk_alert_request FOREIGN KEY (request_id) REFERENCES aid_requests (request_id),
    CONSTRAINT chk_alert_demo_scope CHECK (is_demo = FALSE OR citizen_id IS NOT NULL),
    CONSTRAINT chk_alert_ward CHECK (ward_no IS NULL OR ward_no BETWEEN 1 AND 13),
    INDEX idx_alert_citizen_date (citizen_id, created_at, alert_id)
);
```

### citizen_notifications

```sql
CREATE TABLE IF NOT EXISTS citizen_notifications (
    citizen_id INT NOT NULL,
    alert_id INT NOT NULL,
    read_at TIMESTAMP NULL DEFAULT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (citizen_id, alert_id),
    CONSTRAINT fk_notification_citizen FOREIGN KEY (citizen_id) REFERENCES citizens (citizen_id),
    CONSTRAINT fk_notification_alert FOREIGN KEY (alert_id) REFERENCES alerts (alert_id),
    INDEX idx_notification_unread (citizen_id, read_at)
);
```

### emergency_contacts

```sql
CREATE TABLE IF NOT EXISTS emergency_contacts (
    contact_id INT AUTO_INCREMENT PRIMARY KEY,
    service_name VARCHAR(100) NOT NULL,
    category VARCHAR(60) NOT NULL,
    phone_number VARCHAR(25) NOT NULL,
    ward_no TINYINT UNSIGNED NULL,
    verified_at DATETIME NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    source_url VARCHAR(500) NULL,
    service_note VARCHAR(300) NULL,
    display_order SMALLINT UNSIGNED NULL,
    CONSTRAINT chk_emergency_ward CHECK (ward_no IS NULL OR ward_no BETWEEN 1 AND 13),
    INDEX idx_emergency_active (is_active, ward_no)
);
```

### Triggers for request history

These save a history row when a request is added or its status changes.

```sql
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
```

### Sample data

The page opens with a demo citizen. Run `sql/citizen_home_demo.sql` to add the demo citizen, and `sql/emergency_contacts.sql` to add the emergency contacts.

## 3. Feature Queries

### Choose the citizen

```sql
SET @citizen_id = (SELECT citizen_id FROM citizens WHERE citizen_code = 'DEMO-CITIZEN');
SET @ward_no = (SELECT ward_no FROM citizens WHERE citizen_id = @citizen_id);
SET @is_demo = (SELECT is_demo FROM citizens WHERE citizen_id = @citizen_id);
SET @request_id = (SELECT request_id FROM aid_requests WHERE citizen_id = @citizen_id
                   ORDER BY submitted_at DESC, request_id DESC LIMIT 1);
```

### Citizen details

```sql
SELECT * FROM citizens WHERE citizen_id = @citizen_id;
```

### Aid requests of the citizen

```sql
SELECT * FROM aid_requests
WHERE citizen_id = @citizen_id
ORDER BY submitted_at DESC, request_id DESC;
```

### History of the latest request

```sql
SELECT h.*
FROM aid_request_status_history h
JOIN aid_requests r ON r.request_id = h.request_id
WHERE r.citizen_id = @citizen_id AND r.request_id = @request_id
ORDER BY h.event_at, h.history_id;
```

### Alerts

```sql
SELECT a.*
FROM alerts a
WHERE a.is_demo = @is_demo
  AND (a.citizen_id = @citizen_id OR (a.citizen_id IS NULL AND a.is_demo = FALSE))
  AND (a.ward_no IS NULL OR a.ward_no = @ward_no)
  AND (a.expires_at IS NULL OR a.expires_at > NOW())
ORDER BY FIELD(a.severity, 'CRITICAL', 'WARNING', 'INFO'), a.created_at DESC, a.alert_id;
```

### Notifications

```sql
SELECT a.alert_id, a.title, a.message, n.read_at, n.created_at
FROM citizen_notifications n
JOIN alerts a ON n.alert_id = a.alert_id
WHERE n.citizen_id = @citizen_id
  AND a.is_demo = @is_demo
  AND (a.citizen_id = @citizen_id OR (a.citizen_id IS NULL AND a.is_demo = FALSE))
  AND (a.ward_no IS NULL OR a.ward_no = @ward_no)
  AND (a.expires_at IS NULL OR a.expires_at > NOW())
ORDER BY n.created_at DESC, n.alert_id DESC;
```

### Unread notifications

```sql
SELECT COUNT(*) AS unread
FROM citizen_notifications n
JOIN alerts a ON n.alert_id = a.alert_id
WHERE n.citizen_id = @citizen_id AND n.read_at IS NULL
  AND a.is_demo = @is_demo
  AND (a.citizen_id = @citizen_id OR (a.citizen_id IS NULL AND a.is_demo = FALSE))
  AND (a.ward_no IS NULL OR a.ward_no = @ward_no)
  AND (a.expires_at IS NULL OR a.expires_at > NOW());
```

### Emergency contacts

```sql
SELECT * FROM emergency_contacts
WHERE is_active = TRUE AND verified_at IS NOT NULL
  AND (ward_no IS NULL OR ward_no = @ward_no)
ORDER BY COALESCE(display_order, 65535), category, service_name;
```

### Filter requests

```sql
SELECT * FROM aid_requests
WHERE citizen_id = @citizen_id
  AND status = 'PENDING' AND urgency = 'URGENT' AND request_type = 'Water'
ORDER BY submitted_at DESC, request_id DESC;
```

The same queries are in `sql/citizen_home_queries.sql`.

## 4. Notes

- `aid_requests` uses `citizen_id`, `request_type`, `ward_no` and `urgency`. If your database has an older `aid_requests` table with other columns, talk to the team before changing it.
