package group_test_main;

import controller.CitizenScreens;
import dao.CitizenHomeDaoImpl;
import database.MySqlConnection;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Opens the citizen screens: right-click this file and choose Run File. */
public class CitizenHomeMain {
    public static void main(String[] args) {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {
            // The system look and feel remains available as a fallback.
        }
        SwingUtilities.invokeLater(() -> new CitizenScreens(new CitizenHomeDaoImpl(new MySqlConnection()), null).openHome());
    }
}
