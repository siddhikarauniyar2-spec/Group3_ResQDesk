-- Run once on a fresh, empty reference-data setup, after volunteer_schema.sql.
-- On an existing database, inspect reference rows first; do not rerun blindly.
-- IDs must match the application weekday/time mapping.
USE resqdesk_db;
START TRANSACTION;
INSERT INTO skills (skill_id, skill_name, is_predefined) VALUES
  (1, 'First Aid', 1), (2, 'Driving', 1), (3, 'Cooking', 1),
  (4, 'Rescue', 1), (5, 'Counselling', 1), (6, 'Medical Support', 1),
  (7, 'Translation', 1), (8, 'Logistics', 1), (9, 'Construction', 1),
  (10, 'Communication', 1);
INSERT INTO availability_days (day_id, day_name) VALUES
  (1, 'Monday'), (2, 'Tuesday'), (3, 'Wednesday'), (4, 'Thursday'),
  (5, 'Friday'), (6, 'Saturday'), (7, 'Sunday');
INSERT INTO availability_times (time_id, time_name) VALUES
  (1, 'Morning'), (2, 'Afternoon'), (3, 'Evening'), (4, 'Night');
COMMIT;
