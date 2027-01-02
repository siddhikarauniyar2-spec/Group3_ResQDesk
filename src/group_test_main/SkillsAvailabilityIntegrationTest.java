package group_test_main;

import controller.SkillsAvailabilityController;
import dao.SkillsAvailabilityDaoImpl;
import dao.VolunteerDaoImpl;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import view.SkillsNAvaibality;

public class SkillsAvailabilityIntegrationTest {

    private static final Logger LOGGER
            = Logger.getLogger(SkillsAvailabilityIntegrationTest.class.getName());

    /**
     * Test only: 0 means "not configured". Give the users.id of an existing registered Volunteer
     * account as the first command-line argument, or enter it here on your own computer.
     */
    private static final int TEST_VOLUNTEER_USER_ID = 0;

    public static void main(String[] args) {
        int userId = readUserId(args);

        // The View and the Controller are both created on the EDT.
        SwingUtilities.invokeLater(() -> {
            applyNimbus();

            if (userId <= 0) {
                JOptionPane.showMessageDialog(null,
                        "No valid test user ID was given.\n\n"
                        + "Find the users.id of an existing registered Volunteer\n"
                        + "account in your own database. Then do one of these:\n"
                        + "1. Pass it as the first command-line argument.\n"
                        + "2. Set TEST_VOLUNTEER_USER_ID in\n"
                        + "    SkillsAvailabilityIntegrationTest.java.",
                        "Test user ID needed", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            SkillsAvailabilityController controller = new SkillsAvailabilityController(
                    userId, new SkillsNAvaibality(),
                    new VolunteerDaoImpl(), new SkillsAvailabilityDaoImpl());
            controller.open();
        });
    }

    private static int readUserId(String[] args) {
        if (args.length == 0) {
            return TEST_VOLUNTEER_USER_ID;
        }
        try {
            return Integer.parseInt(args[0]);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static void applyNimbus() {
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
    }
}
