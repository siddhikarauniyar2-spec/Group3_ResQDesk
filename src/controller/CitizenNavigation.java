package controller;

import model.Citizen;

/** Navigation contract for the screens provided by the rest of the team. */
@FunctionalInterface
public interface CitizenNavigation {
    enum Destination {
        REQUEST_AID("Request Aid"), MY_REQUESTS("My Requests"),
        PROFILE_SETTINGS("Profile & Settings"), LOGOUT("Log Out");

        private final String label;
        Destination(String label) { this.label = label; }
        public String label() { return label; }
    }

    /** Called on the Swing event thread with the current citizen, never a typed user ID. Citizen can be null for LOGOUT. */
    void open(Destination destination, Citizen citizen);

    /** Returns false when no Notifications screen is connected. Then Home shows its own list. */
    default boolean openNotifications(Citizen citizen) {
        return false;
    }
}