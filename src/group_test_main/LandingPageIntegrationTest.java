package group_test_main;

import controller.LandingPageController;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import view.LandingPage;

/** Opens the Landing Page alone. It needs no database and no login. */
public class LandingPageIntegrationTest {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(LandingPageIntegrationTest::openLandingPage);
    }

    private static void openLandingPage() {
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        } catch (ReflectiveOperationException | UnsupportedLookAndFeelException e) {
            System.err.println("Nimbus is not available: " + e.getMessage());
        }
        new LandingPageController(new LandingPage()).open();
    }
}
