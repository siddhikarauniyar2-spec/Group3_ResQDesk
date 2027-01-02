-- ResQDesk Weeks 2 and 4 | MySQL 8.0
-- Prerequisite: shared users table already created by authentication module.
-- Existing tables are not changed; compare SHOW CREATE TABLE before use.
USE resqdesk_db;

CREATE TABLE IF NOT EXISTS `volunteers` (
  `volunteer_id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `phone` varchar(20) NOT NULL,
  `location` varchar(255) NOT NULL,
  `registration_status` enum('PENDING','APPROVED') NOT NULL DEFAULT 'PENDING',
  `approved_by` int DEFAULT NULL,
  `approved_at` datetime DEFAULT NULL,
  PRIMARY KEY (`volunteer_id`),
  UNIQUE KEY `uq_volunteers_user_id` (`user_id`),
  CONSTRAINT `fk_volunteers_users` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_volunteers_approved_by` FOREIGN KEY (`approved_by`) REFERENCES `users` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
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
