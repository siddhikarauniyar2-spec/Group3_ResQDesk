-- Dashboard test data is intentionally no longer inserted into resqdesk_db.
-- Run the standalone test/DashboardDataIntegrationTest.java with the project
-- libraries to create its isolated synthetic schema and verify the queries.
-- To inspect shared tables without changing any records:
USE resqdesk_db;
SHOW TABLES;