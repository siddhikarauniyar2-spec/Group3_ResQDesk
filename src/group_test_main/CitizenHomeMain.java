package group_test_main;

import controller.HomeCitizenController;
import dao.CitizenHomeDaoImpl;
import database.MySqlConnection;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import view.HomeCitizen;

/** Opens Citizen Home alone: right-click this file and choose Run File. */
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
        SwingUtilities.invokeLater(() -> new HomeCitizenController(new HomeCitizen(), new CitizenHomeDaoImpl(new MySqlConnection())).open());
    }
}
