
package group_test_main;

import controller.NotificationController;
import dao.NotificationDao;
import dao.NotificationDaoImpl;
import database.DatabaseConnection;
import database.MySqlConnection;
import view.Notifications;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class NotificationsIntegrationTest {

    private static final int TEST_USER_ID = 8;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {

            try {
                UIManager.setLookAndFeel(
                        "javax.swing.plaf.nimbus.NimbusLookAndFeel"
                );
            } catch (Exception e) {
                e.printStackTrace();
            }

            Notifications view = new Notifications();

            DatabaseConnection databaseConnection = new MySqlConnection();

            NotificationDao dao = new NotificationDaoImpl(databaseConnection);

            NotificationController controller =
                    new NotificationController(view, dao, TEST_USER_ID);

            controller.initController();

            view.setLocationRelativeTo(null);
            view.setVisible(true);
        });
    }
}
