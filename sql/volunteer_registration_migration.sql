-- ONE-TIME migration for the old volunteer schema only.
-- Back up first; inspect SHOW CREATE TABLE volunteers before proceeding.
-- Skip if all three columns and the FK already exist. If partially applied, stop
-- and review manually. MySQL ALTER TABLE implicitly commits; no rollback guarantee.
-- Existing profiles are grandfathered as APPROVED; new profiles default to PENDING.
-- Legacy approval metadata remains NULL; do not fabricate an approving user/date.
USE resqdesk_db;
ALTER TABLE volunteers
  ADD COLUMN registration_status ENUM('PENDING','APPROVED') NOT NULL DEFAULT 'APPROVED',
  ADD COLUMN approved_by INT DEFAULT NULL,
  ADD COLUMN approved_at DATETIME DEFAULT NULL,
  ADD CONSTRAINT fk_volunteers_approved_by FOREIGN KEY (approved_by)
    REFERENCES users(id) ON DELETE SET NULL ON UPDATE CASCADE;
ALTER TABLE volunteers ALTER COLUMN registration_status SET DEFAULT 'PENDING';
SHOW CREATE TABLE volunteers;
SELECT registration_status, COUNT(*) AS total FROM volunteers GROUP BY registration_status;
