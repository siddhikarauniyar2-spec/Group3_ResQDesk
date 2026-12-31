-- Read-only checks. Do not share output containing personal account information.
USE resqdesk_db;
SHOW CREATE TABLE users;
SHOW CREATE TABLE volunteers;
SHOW CREATE TABLE skills;
SHOW CREATE TABLE availability_days;
SHOW CREATE TABLE availability_times;
SHOW CREATE TABLE volunteer_skills;
SHOW CREATE TABLE volunteer_available_days;
SHOW CREATE TABLE volunteer_available_times;
SHOW CREATE TABLE volunteer_assignments;

SELECT skill_id, skill_name, is_predefined FROM skills WHERE is_predefined = 1 ORDER BY skill_id;
SELECT day_id, day_name FROM availability_days ORDER BY day_id;
SELECT time_id, time_name FROM availability_times ORDER BY time_id;
SELECT COUNT(*) AS registered_volunteers FROM volunteers;
SELECT status, COUNT(*) AS total FROM volunteer_assignments GROUP BY status;
-- Find local test account IDs without reading passwords.
SELECT id, role FROM users WHERE role = 'Coordinator';
SELECT u.id, u.role FROM users u JOIN volunteers v ON v.user_id = u.id WHERE u.role = 'Volunteer';
