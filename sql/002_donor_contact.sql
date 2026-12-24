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