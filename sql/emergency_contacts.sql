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
