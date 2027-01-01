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
-- Profile rows include pending and approved registrations.
SELECT COUNT(*) AS volunteer_profiles FROM volunteers;
SELECT registration_status, COUNT(*) AS total FROM volunteers GROUP BY registration_status;
SELECT u.id AS user_id, v.volunteer_id, v.registration_status, v.approved_by, v.approved_at
FROM users u LEFT JOIN volunteers v ON v.user_id = u.id
WHERE u.role = 'Volunteer' ORDER BY u.id;
-- Missing profile rows are incomplete; existing rows also require ContactPolicy validation.
-- Legacy approved rows may have NULL approval metadata.
SELECT a.assignment_id, v.user_id, a.assigned_by, a.task_date, t.time_name, a.status
FROM volunteer_assignments a JOIN volunteers v ON v.volunteer_id = a.volunteer_id
JOIN availability_times t ON t.time_id = a.time_id ORDER BY a.assignment_id;
-- Detect active same-slot duplicates (expected: no rows).
SELECT volunteer_id, task_date, time_id, COUNT(*) AS total
FROM volunteer_assignments WHERE status IN ('ASSIGNED','IN_PROGRESS')
GROUP BY volunteer_id, task_date, time_id HAVING COUNT(*) > 1;
SELECT status, COUNT(*) AS total FROM volunteer_assignments GROUP BY status;
-- Find local test account IDs without reading passwords.
SELECT id, role FROM users WHERE role = 'Coordinator';
SELECT u.id, u.role FROM users u JOIN volunteers v ON v.user_id = u.id WHERE u.role = 'Volunteer';
