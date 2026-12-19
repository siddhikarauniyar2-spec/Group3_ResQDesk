package group_test_main;

import controller.VolunteerController;
import dao.VolunteerDAO;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import view.Volunteer;

public class VolunteerIntegrationTest {

    private static final Logger LOGGER
            = Logger.getLogger(VolunteerIntegrationTest.class.getName());

    private static final int TEST_USER_ID = 8;

    public static void main(String[] args) {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ClassNotFoundException | InstantiationException
                | IllegalAccessException | UnsupportedLookAndFeelException ex) {
            LOGGER.log(Level.WARNING, "Could not apply the Nimbus Look and Feel.", ex);
        }

        SwingUtilities.invokeLater(() -> {
            Volunteer volunteerView = new Volunteer();
            VolunteerDAO volunteerDAO = new VolunteerDAO();

            VolunteerController volunteerController
                    = new VolunteerController(TEST_USER_ID, volunteerView, volunteerDAO);
            volunteerController.start();

            volunteerView.setLocationRelativeTo(null);
            volunteerView.setVisible(true);
        });
    }
}