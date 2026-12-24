package group_test_main;

import controller.DonationController;
import view.Donation;
import javax.swing.UIManager;

/** Application entry point; starts the current feature through its controller. */
public class MainMethod {
    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(() -> {
            try {
                for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                    if ("Nimbus".equals(info.getName())) {
                        UIManager.setLookAndFeel(info.getClassName());
                        break;
                    }
                }
            } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ignored) {
                // Swing's default look and feel remains available.
            }
            new DonationController(new Donation()).open();
        });
    }
}