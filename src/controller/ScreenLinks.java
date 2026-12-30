package controller;

import java.sql.SQLException;

/**
 * The connection to the Notifications module and to the teammates' screens. The login code
 * implements it once, after all branches are merged, and passes it to both Controllers.
 * Without it both screens work as before, with a hidden badge and without navigation.
 *
 * userId is always users.id of the signed-in or addressed account, never a volunteer_id.
 */
public interface ScreenLinks {

    /** Every destination of the two sidebars and of the bell. */
    enum Screen {
        DASHBOARD, INCIDENT, AID_REQUEST, INVENTORY, ALLOCATION, SHELTERS, VOLUNTEERS,
        DONATIONS, REPORTS, HOME, SKILLS_AVAILABILITY, NOTIFICATIONS, PROFILE_SETTINGS, LOG_OUT
    }

    /** Runs in the background. Returns the number of unread notifications of the account. */
    int getUnreadCount(int userId) throws SQLException;

    /**
     * Runs in the background, after the assignment was saved. Creates one unread notification
     * of the type VOLUNTEER.
     *
     * @return true when the notification was saved
     */
    boolean notifyVolunteer(int userId, String title, String message) throws SQLException;

    /**
     * Runs on the EDT. Opens the screen through its own Controller, for the signed-in account.
     * onReturn must be run once when the user comes back, so that the badge is read again.
     *
     * @return true when the screen was opened, false when it is not available
     */
    boolean openScreen(Screen screen, int userId, Runnable onReturn);
}
