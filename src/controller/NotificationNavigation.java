package controller;

/**
 * Optional connection from the Notifications screen to the other screens. The team's
 * integration code implements it after the merge. The names of the destinations are the
 * same as in controller.ScreenLinks.Screen, so the implementation can simply forward them.
 */
public interface NotificationNavigation {

    enum Destination {
        DASHBOARD, INCIDENT, AID_REQUEST, INVENTORY, ALLOCATION, SHELTERS, VOLUNTEERS,
        DONATIONS, REPORTS, HOME, SKILLS_AVAILABILITY, PROFILE_SETTINGS, LOG_OUT
    }

    /** The answer to a request. Everything except OPENED is explained to the user. */
    enum Result {
        /** The screen was opened, or the user was logged out. */
        OPENED,
        /** No Controller is connected for this destination yet. */
        NOT_CONNECTED,
        /** The signed-in account may not open this destination. */
        PERMISSION_DENIED,
        /** The login that this screen belongs to has ended. */
        SESSION_EXPIRED
    }

    /**
     * Runs on the EDT.
     *
     * @param userId   users.id of the signed-in account, never a volunteer_id
     * @param onReturn to be run when the user comes back to Notifications. It loads the
     *                 notifications again. Not used for LOG_OUT.
     * @return true when the screen was opened, or when the user was logged out
     */
    boolean openScreen(Destination destination, int userId, Runnable onReturn);

    /**
     * Runs on the EDT. The Notifications screen calls this method. Override it to tell why a
     * destination was not opened. Without an own version, false means "not connected".
     */
    default Result requestScreen(Destination destination, int userId, Runnable onReturn) {
        return openScreen(destination, userId, onReturn)
                ? Result.OPENED : Result.NOT_CONNECTED;
    }
}
