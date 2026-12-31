package controller;

import model.UserAccount;

/**
 * The role rule of both volunteer screens, kept in one place. The Controllers use it to
 * decide, and they pass the role names to the DAO, which checks them again while saving.
 */
final class AccessControl {

    static final String COORDINATOR_ROLE = "Coordinator";
    static final String VOLUNTEER_ROLE = "Volunteer";

    private AccessControl() {
    }

    static boolean hasRole(UserAccount account, String requiredRole) {
        return account != null
                && account.getRole() != null
                && account.getRole().trim().equalsIgnoreCase(requiredRole);
    }

    /** The message for a signed-in user whose account did not pass hasRole(). */
    static String explainRefusal(UserAccount account, String requiredRole) {
        if (account == null) {
            return "Your account was not found. Please log in again.";
        }
        return "Only a " + requiredRole + " account can use this screen.";
    }
}
