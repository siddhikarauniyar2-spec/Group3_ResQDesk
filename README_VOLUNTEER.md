# ResQDesk — Volunteer Management and Skills & Availability

Branch: `nirvik_volunteer` | Weeks 2 and 4

## Scope and status

Standalone modules implemented and locally tested in NetBeans with MySQL. Week 2 covers coordinator registration of existing Volunteer accounts, validation, duplicate prevention and volunteer listing. Week 4 covers predefined/custom skills, days and time selections, persistence, coordinator read-only details, task assignment, scheduling/conflict validation, lifecycle DAO methods, search, combined filters and runtime styling. The separate Week 3 Notifications branch is `nirvik_notifications`. Production login, Volunteer Home GUI, real notifications and team navigation are not connected by this branch.

## MVC and dependencies

- Java Swing, NetBeans GUI Builder (`AbsoluteLayout`), MySQL 8.0, existing MySQL Connector/J and database connection classes. Use the team's configured JDK and libraries (Java 21 was used for local builds).
- `view`: generated JFrame forms plus getters, setters and listener registration. Keep `.java` and `.form` together.
- `model`: data objects. `dao`: interfaces and implementations with prepared SQL and resource management. `controller`: validation, named listeners, runtime styling, background database calls and EDT updates.
- `database`: existing connection classes. Configure connection settings locally using team conventions; do not commit credentials or private IDE configuration.
- `group_test_main`: standalone development launchers, not production entry points. Preserve required images under `src/images`, including `Tick-Vector.png` and existing sidebar/bell assets.

## Database setup

Database name: `resqdesk_db`. Use the team's shared authentication schema first. The exported local `users` definition below is a compatibility reference only; do not replace a teammate's existing table. If the database does not exist, have the team create it and the shared users table before running our scripts. Store passwords as hashes through the team's authentication module.

1. Review existing schema and back up the development database. Run `sql/volunteer_schema.sql` to create missing module tables. `IF NOT EXISTS` does not migrate or validate existing tables; compare their definitions before use.
2. Run `sql/volunteer_seed_data.sql` once only on empty reference tables. If they already contain rows, verify IDs and names against the expected data; do not blindly rerun or overwrite existing IDs. On any seed error stop and roll back the open transaction rather than continuing to COMMIT.
3. Run `sql/volunteer_verification.sql` to inspect structures and reference values. Expected reference counts: 10 predefined skills, 7 days and 4 time groups. The number of volunteers and assignments depends on local data.
4. Create accounts through the team's registration workflow; no local test accounts, passwords, custom test skills or assignments are shipped. Register the Volunteer through Volunteer Management before opening Skills & Availability.

### Shared users table (reference only)

```sql
CREATE TABLE IF NOT EXISTS `users` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(150) NOT NULL,
  `email` varchar(150) NOT NULL,
  `password` varchar(255) NOT NULL,
  `role` varchar(50) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
```

### Week 2 and Week 4 schema queries

```sql
-- ResQDesk Weeks 2 and 4 | MySQL 8.0
-- Prerequisite: shared users table already created by authentication module.
-- Existing tables are not changed; compare SHOW CREATE TABLE before use.
USE resqdesk_db;

CREATE TABLE IF NOT EXISTS `volunteers` (
  `volunteer_id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `phone` varchar(20) NOT NULL,
  `location` varchar(255) NOT NULL,
  PRIMARY KEY (`volunteer_id`),
  UNIQUE KEY `uq_volunteers_user_id` (`user_id`),
  CONSTRAINT `fk_volunteers_users` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `skills` (
  `skill_id` int NOT NULL AUTO_INCREMENT,
  `skill_name` varchar(100) NOT NULL,
  `is_predefined` tinyint(1) NOT NULL DEFAULT '0',
  PRIMARY KEY (`skill_id`),
  UNIQUE KEY `skill_name` (`skill_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `availability_days` (
  `day_id` int NOT NULL,
  `day_name` varchar(20) NOT NULL,
  PRIMARY KEY (`day_id`),
  UNIQUE KEY `day_name` (`day_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `availability_times` (
  `time_id` int NOT NULL,
  `time_name` varchar(20) NOT NULL,
  PRIMARY KEY (`time_id`),
  UNIQUE KEY `time_name` (`time_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `volunteer_skills` (
  `volunteer_id` int NOT NULL,
  `skill_id` int NOT NULL,
  PRIMARY KEY (`volunteer_id`,`skill_id`),
  KEY `skill_id` (`skill_id`),
  CONSTRAINT `volunteer_skills_ibfk_1` FOREIGN KEY (`volunteer_id`) REFERENCES `volunteers` (`volunteer_id`) ON DELETE CASCADE,
  CONSTRAINT `volunteer_skills_ibfk_2` FOREIGN KEY (`skill_id`) REFERENCES `skills` (`skill_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `volunteer_available_days` (
  `volunteer_id` int NOT NULL,
  `day_id` int NOT NULL,
  PRIMARY KEY (`volunteer_id`,`day_id`),
  KEY `day_id` (`day_id`),
  CONSTRAINT `volunteer_available_days_ibfk_1` FOREIGN KEY (`volunteer_id`) REFERENCES `volunteers` (`volunteer_id`) ON DELETE CASCADE,
  CONSTRAINT `volunteer_available_days_ibfk_2` FOREIGN KEY (`day_id`) REFERENCES `availability_days` (`day_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `volunteer_available_times` (
  `volunteer_id` int NOT NULL,
  `time_id` int NOT NULL,
  PRIMARY KEY (`volunteer_id`,`time_id`),
  KEY `time_id` (`time_id`),
  CONSTRAINT `volunteer_available_times_ibfk_1` FOREIGN KEY (`volunteer_id`) REFERENCES `volunteers` (`volunteer_id`) ON DELETE CASCADE,
  CONSTRAINT `volunteer_available_times_ibfk_2` FOREIGN KEY (`time_id`) REFERENCES `availability_times` (`time_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `volunteer_assignments` (
  `assignment_id` int NOT NULL AUTO_INCREMENT,
  `volunteer_id` int NOT NULL,
  `assigned_by` int NOT NULL,
  `task_name` varchar(150) NOT NULL,
  `description` text,
  `location` varchar(255) NOT NULL,
  `task_date` date NOT NULL,
  `time_id` int NOT NULL,
  `status` enum('ASSIGNED','IN_PROGRESS','COMPLETED','CANCELLED') NOT NULL DEFAULT 'ASSIGNED',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `started_at` datetime DEFAULT NULL,
  `completed_at` datetime DEFAULT NULL,
  PRIMARY KEY (`assignment_id`),
  KEY `assigned_by` (`assigned_by`),
  KEY `time_id` (`time_id`),
  KEY `idx_volunteer_status` (`volunteer_id`,`status`),
  KEY `idx_task_date` (`task_date`),
  CONSTRAINT `volunteer_assignments_ibfk_1` FOREIGN KEY (`volunteer_id`) REFERENCES `volunteers` (`volunteer_id`),
  CONSTRAINT `volunteer_assignments_ibfk_2` FOREIGN KEY (`assigned_by`) REFERENCES `users` (`id`),
  CONSTRAINT `volunteer_assignments_ibfk_3` FOREIGN KEY (`time_id`) REFERENCES `availability_times` (`time_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
```

### Reference seed queries

```sql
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
```

### Verification queries

```sql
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
```

## Run locally (development database only)

Clean and Build. Run `group_test_main.VolunteerIntegrationTest` for an existing Coordinator, or `group_test_main.SkillsAvailabilityIntegrationTest` for an existing registered Volunteer. Both default test IDs are `0` (not configured). Supply the local `users.id` as the first command-line argument using a suitable run configuration, or temporarily change the test constant on your own computer and use Run File. Restore the constant to `0` before committing. A missing/nonpositive/non-numeric ID produces an instructional message. Positive IDs are checked for the required account/role by the controller; these launchers do not authenticate credentials, so never expose them as production entry points. Names, roles and avatar initials are loaded from the database.

`AssignmentLifecycleTest.java` was a temporary console utility and is intentionally excluded. The real lifecycle Model and DAO are retained. Open all screens through their controllers, not the generated View main.

## Volunteer Home integration — required from the Home developer

The Home controller must receive the authenticated `users.id` and an injected `VolunteerAssignmentDao`. The composition/login code can instantiate `VolunteerAssignmentDaoImpl`. Use `AccessControl.VOLUNTEER_ROLE` from the `controller` package (package-private class/constant); outside that package use the agreed role value `Volunteer` or a team-approved shared role constant. `volunteer_id` is not the account ID. Ensure the user has a registered volunteer profile. Use `VolunteerAssignment.getAssignmentId()` for the selected task.

| Home feature | DAO call |
| --- | --- |
| All own assignments | `findByUserId(userId, role)` |
| Today's tasks | `findByUserIdAndDate(userId, role, LocalDate.now())` |
| Active tasks | `findActiveByUserId(userId, role)` |
| Completed history | `findCompletedByUserId(userId, role)` |
| Active count | `countActiveByUserId(userId, role)` |
| Completed count | `countCompletedByUserId(userId, role)` |
| Start | `startAssignment(userId, role, assignmentId)` |
| Complete | `completeAssignment(userId, role, assignmentId)` |

Show Start only for `ASSIGNED`, Complete only for `IN_PROGRESS`, and neither for `COMPLETED` or `CANCELLED`. The DAO verifies role, profile, ownership and status and records timestamps. On true show success; on false show refusal; on SQLException show an appropriate error. Reload tasks and counts after every result (including false); disable actions while a request is pending. Use SwingWorker for DAO calls and EDT for screen changes. Coordinator status is updated when its list reloads. The current policy permits starting before the scheduled date and multiple simultaneous in-progress tasks; confirm any policy changes with the team. No cancellation UI is provided. Keep application and database date/time settings aligned.

To open Skills & Availability from Home, create the following on the EDT with the authenticated ID and active session links:

```java
new SkillsAvailabilityController(userId, new view.SkillsNAvaibality(),
        new VolunteerDaoImpl(), new SkillsAvailabilityDaoImpl(), screenLinks).open();
```

Use imports from `controller` and `dao` as needed. Do not add SQL or business logic to the Home View. Do not recreate the assignment DAO.

## ScreenLinks and Notifications integration

`controller.ScreenLinks` is a shared interface already in this branch. Keep one copy after merging; do not duplicate it in the Notifications branch. The team composition/login code must implement it once per authenticated session and inject it into both controllers. Merely merging branches does not connect them.

```java
int getUnreadCount(int userId) throws SQLException;
boolean notifyVolunteer(int userId, String title, String message) throws SQLException;
boolean openScreen(ScreenLinks.Screen screen, int userId, Runnable onReturn);
```

- `getUnreadCount`: background call; delegate to the real Notification DAO for the authenticated account only. Reject stale sessions and cross-account requests; do not return false zero for failure.
- `notifyVolunteer`: background call after assignment commit. Use the recipient's `users.id`, notification type `VOLUNTEER`, title and message supplied by controller, unread state. Verify actual Notification model/DAO constructors and creation signature after merge. Authorize the coordinator session; recipient may differ from the signed-in coordinator. One attempt per successful assignment; notification failure does not undo the assignment. No automatic retry or atomic cross-module transaction.
- `openScreen`: EDT; route enum destinations through their real controllers using the current authenticated session. Return false for unavailable destinations. Call `onReturn` once when returning; do not invoke stale callbacks after logout. Use session-scoped windows, avoid duplicate Notifications windows, dispose on close rather than exiting the app. Verify actual Notifications controller close behavior and make its profile header use the signed-in account rather than design placeholders.
- Standalone (null links): red `3` is a demonstration value, not a database count; unavailable navigation is silent. No fake notifications are inserted. Connected: actual counts, zero hidden, 99+ capped, grey `?` on failure. Refresh on opening/return, not continuous polling. The coordinator badge does not count notifications delivered to a volunteer.
- Preserve account/session isolation across EDT and background workers with thread-safe session state. On logout invalidate old callbacks and close old windows. Do not use a globally shared notification window across accounts.

Coordinator construction on EDT after authentication:

```java
new VolunteerController(userId, new view.Volunteer(), new VolunteerDaoImpl(),
        new SkillsAvailabilityDaoImpl(), new VolunteerAssignmentDaoImpl(), screenLinks).open();
```

Other team screens must style their own active sidebar items: dark green `#195B40`, white icon/text; inactive white background. This branch styles its own two screens only. Keep the existing view names to preserve NetBeans form references.

## Submission notes

Commit module Java sources, form files, required images, SQL scripts and documentation. Do not commit `build/`, `dist/`, `nbproject/private/`, local credentials or raw destructive dumps. Existing tracked generated files need separate Git review; ignore rules alone do not untrack them. Keep the Notifications branch separate until the team integrates it. Standalone functionality was locally tested; real production navigation and notification delivery still require integration testing.
