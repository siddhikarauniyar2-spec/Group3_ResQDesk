# Dashboard integration (dashbord_nawaraj)

## Run

Open the project in NetBeans and press F6 (DashboardMain). Configure DB_PASSWORD
locally for MySQL; no password belongs in Git or in a SQL script. The standalone
launcher is a clearly labelled classroom preview, not a login. The real login
controller should pass the authenticated coordinator ID to DashboardController.
Notifications only load for a supplied positive authenticated user ID.

Dashboard is read-only: it queries the existing resqdesk_db tables. Do not run
old Dashboard seed/setup SQL against the group database. The SQL files in this
branch are diagnostic queries, not competing table definitions.

## Current module snapshots

The published Java sources were compiled unmodified with Java 21 and their own
original image resources. The small module JARs are isolated so common names such
as Logo.png and Incident_icon.png cannot overwrite another member's artwork.
They are not substitute implementations. Original source and authorship remain
on the branches below; the Dashboard only supplies navigation adapters.

| Snapshot | Source ref and commit | Current verification |
| --- | --- | --- |
| incident.jar | profile_and_settings_jidesh @ 622cd43f6bde5c66dec5a3a20a40b02660f0ae0a | Actual Incident screen opened, rows loaded. Active count unavailable: no incident lifecycle status column. |
| aid-shelter.jar | siddhika_aid_request @ ceba3ba8ef18f0839d4dbafac058db4c505dcb56 | Shelter screen opened and occupancy loaded. The Aid Request screen is gated because the current Citizen schema has different columns. |
| donation.jar | Donation_nawaraj @ b1b8fb649e425b4e458169563251965800932309 | Actual Donation screen opened and existing data loaded. |
| landing.jar | nirvik_landingpage @ 6d73853f776c14ff7aaff3122d15cdb317a1f233 | Original landing view opened on Dashboard logout. Login/register integration remains separate. |

Other branches were inspected but not used as live screens: Inventory and
Allocation (Rinzin_resource-management) use in-memory data rather than a verified
shared stock/allocation DAO; Volunteer (nirvik_volunteer) requires the missing
users table and does not store assignment status; Profile & Settings is a
view without an account controller; Reports expects the teammate aid-request
columns/request_date not present in this local database. No teammate branch was
merged, modified, or pushed.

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

To update after a teammate changes a feature: fetch the specific branch, compare
schema/launcher changes, compile the unchanged new snapshot in an isolated
checkout, re-run its UI and DAO checks, then replace only the module snapshot
and integration adapter if needed. Keep the source ref and commit recorded here.
Do not overwrite other members' files or run a database reset.

## Tests

- Full NetBeans Ant build and actual DashboardMain startup.
- DashboardDataIntegrationTest (standalone Java test) creates and removes a
  randomly named disposable schema, not resqdesk_db. It checks active/pending/
  urgent, inactive shelters, mixed-unit allocation, demo isolation and schema gating.
- Manual/programmatic UI smoke: search, filter/reset, open Incident, Shelter and
  Donation (green selected navigation), return to Dashboard, report six blocked
  routes, logout to LandingPage. The test did not create or modify real records.