# ResQDesk — Notifications Module

**Status:** Batch A implementation installed and locally acceptance-tested; Batch B documentation.
**Development branch:** `nirvik_notifications`
**Schema reference:** MySQL 8.0.46 structure-only export, 31 December 2026.

## 1. Purpose and completed functionality

Notifications receives, displays and manages alerts for the authenticated account. Other modules detect business events and request notification creation. This screen does not itself detect low inventory, shelter capacity, incident submissions or volunteer assignments.

Implemented features:

- Account-specific notification retrieval and unread count, Coordinator and Volunteer layouts, authenticated account name and avatar initials.
- All / Unread / Read filters; case-insensitive live search of title, message and type, combined with the status filter.
- Left-click to mark one notification read; hover, search and right-click do not mark it read. Protection against duplicate clicks across rebuilt rows.
- Mark all as read for the current account, persistent read status, relative timestamps, dynamic list height and scrolling beyond six rows.
- Red unread badge, zero-count hiding, unknown-count indicator and database retry state.
- High-DPI logo, SVG icons with PNG fallbacks, rounded status pills, Java2D avatar and badge, Nimbus appearance.
- EDT-safe screen lifecycle, background database work, account validation, navigation warnings and return callbacks.

New records appear when Notifications is opened or refreshed using the bell. Automatic background polling and real-time push delivery are not implemented.

## 2. Requirements and setup

- Apache NetBeans, Ant-based Java Swing project, AbsoluteLayout library.
- Java 21 project source/target; local development tested on JDK 26. Use a compatible JDK. The existing source/target compiler warning does not establish Java 21 runtime compatibility for the entire project.
- MySQL 8.0.46, local `resqdesk_db`, shared `users` table created by the account module first.
- Existing database connection classes; local `DB_PASSWORD` environment variable as required by `MySqlConnection`. Never commit credentials. Restart the IDE if needed after changing the environment.
- Keep Nimbus; FlatLaf is used for SVG rendering, not as the application look and feel.

The following JARs belong in the project-root `lib/` folder and must remain on the compile and runtime classpaths using relative paths:

| Library | File |
|---|---|
| MySQL Connector/J | `mysql-connector-j-26.10.0.jar` |
| FlatLaf | `flatlaf-3.7.jar` |
| FlatLaf Extras | `flatlaf-extras-3.7.jar` |
| JSVG | `jsvg-2.0.0.jar` |

Keep the existing NetBeans AbsoluteLayout reference. Install/configure it in NetBeans if it is not available on a teammate's machine. See the separately prepared third-party notices before redistribution.

### Standalone development run

1. Set up the shared database and an existing test account with role `Coordinator` or `Volunteer`.
2. Run `sql/notifications_schema.sql` if the Notifications table does not yet exist. Verify the structure afterwards.
3. Optionally use the seed script for sample records.
4. Clean and Build in NetBeans.
5. Run `src/group_test_main/NotificationsIntegrationTest.java` with Shift+F6, supplying a positive existing `users.id` as the first argument or temporarily setting `TEST_USER_ID` locally. Restore the constant to `0` before committing.
6. For local F6 testing only, select `group_test_main.NotificationsIntegrationTest` in Project Properties → Run → Main Class. Restore the agreed application launcher before merging; never substitute this test launcher for production authentication.

The standalone launcher is not a login mechanism and must not be used to bypass production authentication.

## 3. MVC structure and public API

| File | Responsibility |
|---|---|
| `src/view/Notifications.java` and `Notifications.form` | NetBeans GUI and simple getters/listener registration |
| `src/model/Notification.java` | Notification data |
| `src/model/NotificationAccount.java` | Account name and role |
| `src/dao/NotificationDao.java` | Persistence contract |
| `src/dao/NotificationDaoImpl.java` | Prepared SQL and database access |
| `src/controller/NotificationController.java` | Event handling, validation, rendering, state and lifecycle |
| `src/controller/NotificationNavigation.java` | Optional navigation contract |
| `src/database/DatabaseConnection.java`, `MySqlConnection.java` | Existing connection mechanism |
| `src/group_test_main/NotificationsIntegrationTest.java` | Local development launcher |

DAO methods (all declare `SQLException`):

```java
boolean createNotification(Notification notification);
List<Notification> getNotificationsByUserId(int userId);
int getUnreadCount(int userId);
boolean markAsRead(int notificationId, int userId);
boolean markAllAsRead(int userId);
NotificationAccount findAccount(int userId);
```

The View must not perform SQL, validation, dialogs or runtime styling. Keep handwritten View methods below the generated variables declaration; preserve `initComponents()` and `.form` synchronization. Controller owns runtime behavior. Model holds data; DAO owns SQL. Do not move database work onto the EDT.

## 4. Database and SQL scripts

The verified `notifications` table uses InnoDB, `utf8mb4`, `utf8mb4_0900_ai_ci`.

| Column | Definition |
|---|---|
| `id` | INT NOT NULL AUTO_INCREMENT PRIMARY KEY |
| `user_id` | INT NOT NULL |
| `type` | VARCHAR(50) NOT NULL |
| `title` | VARCHAR(150) NOT NULL |
| `message` | TEXT NOT NULL |
| `is_read` | TINYINT(1) NOT NULL DEFAULT 0 (BOOLEAN equivalent) |
| `created_at` | DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP |

`idx_notifications_user_id` indexes `user_id`. `fk_notifications_users` references `users(id)` with ON DELETE CASCADE; deleting a user therefore deletes that user's notifications. The shared account table is owned by the authentication module, not this module.

| Script | Usage |
|---|---|
| `sql/notifications_schema.sql` | Non-destructive CREATE TABLE IF NOT EXISTS; requires existing database and users table. Does not migrate incompatible tables. |
| `sql/notifications_seed.sql` | Optional development samples; configure `@recipient_id` from NULL to an existing test account. Six types, four unread and two read. Sequential re-runs avoid matching sample duplicates; not a concurrency-safe uniqueness mechanism. |
| `sql/notifications_verification.sql` | Read-only checks of schema, indexes, foreign keys, counts, types, invalid states and possible duplicates. |

Do not import or commit the raw MySQL dump: it contains DROP TABLE statements. Do not recreate teammates' tables, disable foreign-key checks, reset auto-increment values, export account records or use local test IDs as production recipients. Repeated real events may legitimately have matching messages; do not automatically delete them.

## 5. How the complete notification system will work

```mermaid
flowchart TD
    V[Volunteer] --> S
    I[Inventory] --> S
    R[Incident] --> S
    A[Aid Request] --> S
    H[Shelters] --> S
    D[Allocation] --> S
    S[Application integration service] -->|Event, recipient, type, title, message| DAO[NotificationDao.createNotification]
    DAO --> DB[(MySQL notifications table)]
    DB --> N[Notifications module]
    N --> U[Displays notifications for signed-in user]
```

The application integration service is a **proposed post-merge requirement**, not an already installed central service. The DAO creation API is implemented and ready to be reused. Each producer detects its own event, selects authorized recipients, and requests creation after its business operation succeeds.

### Already prepared

- `createNotification()` in `NotificationDao` and `NotificationDaoImpl`.
- User-specific notification storage.
- All six supported notification types and corresponding icons.
- Notification retrieval and display system.
- `NotificationNavigation` integration contract.
- Volunteer branch's `ScreenLinks.notifyVolunteer()` integration contract (available when the relevant branches are combined).

Connecting the actual event producers, shared navigation and authentication/session services remains post-merge work.

### Suggested events and recipients

These are proposed integration mappings, not claims that the producer modules already implement them. Confirm recipient policies with the team.

| Producer | Successful event | Type | Suggested recipient |
|---|---|---|---|
| Volunteer | Registration or assignment | `VOLUNTEER` | Authorized coordinator for registration; assigned volunteer for assignment |
| Inventory | Stock crosses minimum threshold | `LOW_STOCK` | Responsible coordinator |
| Incident | Incident report saved | `REPORT` | Responsible coordinator |
| Aid Request | Urgent request saved | `AID_REQUEST` | Responsible coordinator |
| Shelters | Occupancy crosses configured threshold | `SHELTER_ALMOST_FULL` | Responsible coordinator |
| Allocation | Distribution completed | `DISTRIBUTION` | Relevant coordinator or assigned participant, according to policy |

## 6. Sending notifications from other modules

Always trigger notifications **after successful business operations**, preferably after the business transaction commits. Use the recipient's **`users.id`**, never `volunteer_id`, `assignment_id` or another table's ID. Reuse `NotificationDao.createNotification()`; do not duplicate notification SQL in producer modules.

Example integration-service method (proposed Java code, not a new installed class):

```java
// Imports: dao.NotificationDao, model.Notification, java.sql.SQLException
// Execute on a background worker, not the Swing EDT.
static boolean sendAssignmentNotification(
        NotificationDao dao, int recipientUserId, String taskName)
        throws SQLException {
    Notification notification = new Notification(
            recipientUserId,
            "VOLUNTEER",
            "New volunteer assignment",
            "You have been assigned to: " + taskName,
            false,
            null);
    return dao.createNotification(notification);
}
```

The current DAO INSERT uses the database timestamp default, so the constructor's timestamp is not written by this method. Use a shared injected DAO such as `new NotificationDaoImpl(new MySqlConnection())` at application composition time. Validate the recipient and permission, supported type, nonblank title/message, title length (150), and applicable data limits before calling it. Handle `false` and `SQLException` separately from successful business operations; avoid misleading users into repeating an already committed assignment. Define retry/deduplication policy for real events. The current separate DAO connection does not provide an atomic transaction with other modules' business updates; a transactional outbox or coordinated persistence design would be a future team decision if guaranteed delivery is required.

For the Volunteer branch, implement its existing `ScreenLinks.notifyVolunteer(int userId, String title, String message)` by delegating to this same DAO using type `VOLUNTEER`. Its `getUnreadCount(int userId)` should delegate to the shared DAO, with database exceptions handled by the calling Controller. Both calls belong on background threads. Keep the existing interface and check its actual source when merging; do not introduce a duplicate `ScreenLinks`.

## 7. Connecting Dashboard and all other screens

**Do not delete the Integration Required warning.** It is intentional in standalone testing. Connect the destination successfully and it will no longer appear for that destination.

Current flow: sidebar click → `NotificationNavigation` → missing service/destination → Integration Required warning.

Integrated flow: sidebar click → `NotificationNavigation.requestScreen(...)` → actual application navigation service → destination Controller opens → `Result.OPENED` → no warning.

### Destination mapping

| Coordinator | Volunteer |
|---|---|
| DASHBOARD | HOME |
| INCIDENT | SKILLS_AVAILABILITY |
| AID_REQUEST | Notifications (current screen; refresh via bell/sidebar) |
| INVENTORY | PROFILE_SETTINGS |
| ALLOCATION | LOG_OUT |
| SHELTERS | |
| VOLUNTEERS | |
| DONATIONS | |
| REPORTS | |
| PROFILE_SETTINGS | |
| LOG_OUT | |

The `NotificationNavigation.Destination` enum does not contain NOTIFICATIONS: that direction is handled by the application opening the Notifications Controller. The Volunteer `ScreenLinks.Screen` enum does include NOTIFICATIONS. Connect both directions without inventing duplicate enums or changing the existing contracts unnecessarily.

The existing interface exposes:

```java
boolean openScreen(Destination destination, int userId, Runnable onReturn);
Result requestScreen(Destination destination, int userId, Runnable onReturn);
```

The latter is a default method mapping `true` to `OPENED` and `false` to `NOT_CONNECTED`. Override it in the real adapter to distinguish `PERMISSION_DENIED` and `SESSION_EXPIRED`. These calls run on the EDT. Do not block it with JDBC. The real session owner must verify authenticated identity and role permissions; the screen's confirmed account snapshot alone is not a replacement for shared session authorization.

### Example A — Open Notifications from Dashboard or another screen

```java
// In the application composition/navigation layer on the EDT.
// dao and navigation are shared, configured application objects.
// signedInUserId comes from the authenticated session.
NotificationController notifications = new NotificationController(
        new view.Notifications(), dao, signedInUserId, navigation);
notifications.open(() -> dashboardView.setVisible(true));
```

Here `dashboardView` represents the actual teammate-owned Dashboard view. This example assumes the caller hides its own screen when opening Notifications. Reuse one Notifications Controller for that session; do not instantiate it on every click. An already-open instance is brought forward and retains the original owner's callback. On logout or account change call `endSession()` and create a new instance for the next session. `close()` returns to the owner; `endSession()` does not. Construct Swing components on the EDT.

### Example B — Connect outgoing navigation

The following is an adapter pattern for the team's application service, not a drop-in replacement for any existing source file. `SessionRouter` below is a proposed interface to be implemented around the real login/session state and actual destination Controllers.

```java
import controller.NotificationNavigation;

interface SessionRouter {
    boolean isActiveUser(int userId);
    boolean mayOpen(NotificationNavigation.Destination destination, int userId);
    boolean openDestination(NotificationNavigation.Destination destination,
                            int userId, Runnable onReturn);
}

final class NotificationsNavigationAdapter implements NotificationNavigation {
    private final SessionRouter router;

    NotificationsNavigationAdapter(SessionRouter router) {
        this.router = router;
    }

    @Override
    public boolean openScreen(Destination destination, int userId,
                              Runnable onReturn) {
        return requestScreen(destination, userId, onReturn) == Result.OPENED;
    }

    @Override
    public Result requestScreen(Destination destination, int userId,
                                Runnable onReturn) {
        if (!router.isActiveUser(userId)) return Result.SESSION_EXPIRED;
        if (!router.mayOpen(destination, userId)) return Result.PERMISSION_DENIED;
        return router.openDestination(destination, userId, onReturn)
                ? Result.OPENED : Result.NOT_CONNECTED;
    }
}
```

The team implements `openDestination` using its real Controllers, for example dispatching DASHBOARD to the Dashboard Controller's actual open method, and SKILLS_AVAILABILITY to the Volunteer module's actual Skills Controller. No fabricated Controller constructor is required. Only return success after the destination really opens. An unconnected destination returns false. Unexpected runtime failures may propagate to the existing Notifications error handling rather than being reported as success.

The router owns window visibility/focus and duplicate-window prevention. The Notifications return callback supplied to it refreshes the list; it does not itself restore visibility. If the router hides Notifications, it must restore the same window when the destination returns and invoke that callback once on the EDT, without creating another session or invoking an obsolete callback. Do not close/end the Notifications Controller merely to temporarily hide it. For LOG_OUT, invalidate the shared session, close other session windows and return success only when logout succeeds; do not invoke the return callback. The Notifications Controller ends its own session after successful logout. Retain appropriate error warnings for genuinely unavailable destinations.

After both branches are merged, an adapter may map same-named destinations to `ScreenLinks.Screen` using `valueOf(destination.name())`; verify the actual enum and session checks first. Do not map expired/denied requests to successful results. The team must connect actual screens and test them; these examples describe the integration boundary and have not been compiled against teammates' final Controllers.

## 8. Assets and visual preservation

Keep `src/images/svg/` with these 22 exact resource names:

- Sidebar: `dashboard.svg`, `incident.svg`, `aid-request.svg`, `inventory.svg`, `allocation.svg`, `shelter.svg`, `volunteer.svg`, `donation.svg`, `reports.svg`, `profilensettings.svg`, `logout.svg`.
- Top bar: `searchicon.svg`, `filters.svg`, `iconamoon_notification.svg`.
- Cards: `mdi_alert-outline.svg`, `material-symbols-light_volunteer-activism-outline-rounded.svg`, `andrsrxn_tent.svg`, `mdi_account-group-outline.svg`, `mdi_check-circle-outline.svg`, `lsicon_report-outline.svg`.
- Volunteer: `home.svg`, `skills-availability.svg`.

Keep PNG resources for NetBeans Design View and runtime fallback. The generated View requires the exact filename `ResQDesk_White_160x147 fin.png` (one `.png` extension). Keep `ResQDesk_White_320x294.png` and `ResQDesk_White_480x441.png` for high-DPI variants. Missing generated View image resources can cause construction to fail before runtime fallbacks are available. Preserve the `.form`, current component names, relative resource paths, role-specific layout and original artwork. Do not rasterize all SVGs into fixed low-resolution PNGs or activate a different look and feel as a shortcut.

## 9. Integration rules and merge safety — required team procedure

**Connect, preserve and test. Do not blindly replace completed module files.** The Volunteer and Notifications modules have undergone implementation, audit and local testing. Both branches' working behavior must survive integration.

1. Back up committed work and create a dedicated integration branch from the agreed base. Review diffs before merging each feature branch. Keep the feature branches intact.
2. Resolve conflicts file by file, preserving the intended behavior from both branches. Never blindly accept all current/incoming changes or use a whole-file replacement to silence conflicts. Review shared launcher, navigation interfaces, database classes, `project.properties`, assets and SQL particularly carefully.
3. Do not rewrite tested Controllers, Models, DAOs or Views merely to connect another screen. Prefer a shared composition/adapter layer. Preserve public methods, constructors, role permissions, session lifecycle, background database operations and return callbacks. Coordinate any necessary changes with the original module developer and review them before merging.
4. Preserve NetBeans-generated GUI and paired `.form` files, PNG fallback assets, SVGs, logo variants and relative library dependencies. Do not overwrite shared configuration with machine-specific absolute paths or private NetBeans settings.
5. Preserve the shared schema and account ownership; never import a destructive dump or delete other modules' records to resolve conflicts. Use reviewed, additive migrations where necessary. Keep database credentials, private files and test identities out of Git.
6. Use pull requests and team review; enable branch protection where available. Never force-push a shared branch to fix ordinary conflicts. Retain original commits and backups so unintended changes can be recovered.
7. Clean and Build and run the regression checklist before merging into the shared branch. A successful Git merge or build is not proof of successful functional integration.

Documentation is guidance, not technical enforcement; repository permissions and review policies must be configured by the team.

## 10. Local acceptance results and post-merge regression checklist

Local Windows/MySQL acceptance testing demonstrated both role layouts, all six card types, unread badges (Coordinator six, Volunteer one), six-row layout, scrolling, search and filters, shrinking list, click-to-read, mark-all, persistence after relaunch and recovery after stopping/restarting the local MySQL service. Hover and right/double-click behavior were reported passed by the developer. The Aid Request navigation warning and white icon were shown in the local screenshots. Actual connected teammate destinations were not available in standalone tests.

After integration, verify:

- [ ] Clean and Build on another teammate's machine with relative dependencies and the real login launcher.
- [ ] Correct authenticated account and role; reject unauthorized destinations and invalid/expired sessions.
- [ ] Open Notifications from Dashboard and Volunteer screens; return to the correct owner without duplicates.
- [ ] Every actual outgoing destination opens without Integration Required when connected; unconnected destinations still warn, and failed selection restores correctly.
- [ ] Logout and account switching invalidate old Controllers/callbacks.
- [ ] Successful producer operations send the expected type to the correct `users.id`; failed operations do not send; notification failures are reported appropriately.
- [ ] Volunteer registration, skills/availability and assignment workflows still work; the assigned volunteer receives the correct notification.
- [ ] Recipient isolation, unread counts, bell refresh, search by title/message/type, combined filters and placeholder behavior.
- [ ] Hover and right-click leave records unchanged; single and double-click affect only the intended row; mark-all persists after relaunch.
- [ ] Empty, loading, unknown-count, database-error and retry behavior (only simulate outages on a disposable local database).
- [ ] All SVGs including masked Aid Request icons, PNG fallbacks, selected white icons, logo scaling, avatar, badge 99+ and card layout at target display scales.
- [ ] SQL verification script returns expected schema and no unexplained invalid types, read states or orphan records.

## 11. Known boundaries and release preparation

- The standalone implementation is not the integrated application. Actual event producers and navigation adapters still need team implementation and testing.
- The fixed-size layout may exceed some small displays at high scaling; local screenshots do not establish all DPI combinations or mixed-monitor behavior.
- SQL scripts were prepared from the verified structure; execute verification locally and test installation/seeding on a disposable database before claiming script execution coverage.
- Review library/icon licenses and retain required notices before redistribution. Some icon provenance requires confirmation from original Figma/Iconify sources; do not guess licenses from filenames alone.
- Reset `TEST_USER_ID` to `0`, restore agreed Main Class, inspect Git status/diffs, exclude build outputs and private settings, keep required JARs/assets and SQL/README files. Commit/push only after approval; do not merge or force-push on behalf of another developer.

**Final integration objective:** connect the existing working modules without losing any of their tested functionality.
