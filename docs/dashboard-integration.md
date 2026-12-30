# Dashboard integration (dashbord_nawaraj)

## Run

In NetBeans, right-click group_test_main/DashboardMain and choose Run File. Configure DB_PASSWORD
locally for MySQL; no password belongs in Git or in a SQL script. The standalone
launcher is a clearly labelled classroom preview, not a login. The real login
controller should pass the authenticated coordinator ID to DashboardController.

Dashboard is read-only: it queries the existing resqdesk_db tables. Do not run
old Dashboard seed/setup SQL against the group database. The SQL files in this
branch are diagnostic queries, not competing table definitions.

## Teammate screens

This branch contains only the Dashboard. The menu buttons, the bell and the
"View all" links show a message until the team merges the other screens. Connect
them in showPage() of DashboardController after the merge.

## Metrics and availability

- Pending and urgent requests: use the teammate schema when compatible; otherwise
  use the existing Citizen Home schema. Classroom preview reads demo citizens only;
  authenticated Dashboard reads non-demo citizen rows. This does not make the
  incompatible Aid Request Management screen available.
- Active incidents: only actual ACTIVE status records when the team supplies a
  stored lifecycle column. A dash is unavailable, not zero.
- Shelter space: sum remaining capacity of non-inactive shelters. Occupancy table
  includes every shelter and its derived Available/Nearly Full/Full/Inactive status.
- Distributed items: count completed goods allocation records, excluding cash.
  Clicking the value shows quantities grouped by ward, item and unit. Never sum
  kilograms, litres, pieces and cash into one invented number.
- Low stock and assigned volunteers display a dash until the verified team schema
  stores the needed data. Search filters both tables; Filters restricts urgent aid
  type and shelter status; Dashboard resets and reloads from MySQL.

## Tests

- Full NetBeans build and DashboardMain startup.
- DashboardDataIntegrationTest (standalone Java test) creates and removes a
  randomly named disposable schema, not resqdesk_db. It checks active/pending/
  urgent, inactive shelters, mixed-unit allocation, demo isolation.
- Screen check: numbers, search, filters, menu messages and log out.
