package group_test_main;

import controller.NotificationController;
import dao.NotificationDao;
import dao.NotificationDaoImpl;
import database.MySqlConnection;
import view.Notifications;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Opens the Notifications screen for local development tests only. This is not a login.
 */
public class NotificationsIntegrationTest {

    /**
     * 0 means "not configured". For a local test, give an existing users.id as the first
     * command-line argument, or enter it here. Set it back to 0 before you commit.
     */
    private static final int TEST_USER_ID = 0;

    public static void main(String[] args) {
        int userId = readUserId(args);

        if (userId <= 0) {
            printInstructions();
            return;
        }

        SwingUtilities.invokeLater(() -> openNotifications(userId));
    }

    /** Returns 0 when the argument is not a positive number that fits into an int. */
    private static int readUserId(String[] args) {
        if (args.length == 0) {
            return TEST_USER_ID;
        }

        try {
            return Math.max(0, Integer.parseInt(args[0].trim()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static void printInstructions() {
        System.out.println("No valid test user ID was given, so no screen was opened.");
        System.out.println("Find the users.id of an existing account in your own database.");
        System.out.println("Then do one of these:");
        System.out.println("  1. Pass it as the first command-line argument (a whole number above 0).");
        System.out.println("  2. Set TEST_USER_ID in NotificationsIntegrationTest.java for a local test.");
    }

    private static void openNotifications(int userId) {
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        } catch (Exception e) {
            e.printStackTrace();
        }

        NotificationDao dao = new NotificationDaoImpl(new MySqlConnection());
        new NotificationController(new Notifications(), dao, userId).open();
    }
}
