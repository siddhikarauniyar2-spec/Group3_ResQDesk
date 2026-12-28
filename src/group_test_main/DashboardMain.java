package group_test_main;

import controller.DashboardController;
import java.awt.EventQueue;
import javax.swing.UIManager;
import view.Dashbord_Resq;

/**
 * Opens the dashboard. Run this file with Shift+F6.
 *
 * @author Nirjala
 */
public class DashboardMain {

    // Explicit classroom preview; a real login must supply its authenticated coordinator ID.
    private static final int USER_ID = 0;

    public static void main(String[] args) {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                }
            }
        } catch (Exception e) {
            System.out.println("Nimbus is not available: " + e.getMessage());
        }
        EventQueue.invokeLater(() -> new DashboardController(new Dashbord_Resq(), USER_ID).open());
    }
}
