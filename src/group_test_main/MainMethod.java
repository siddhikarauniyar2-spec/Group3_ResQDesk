package group_test_main;

import controller.ShelterController;
import view.ShelterManagement;
import javax.swing.SwingUtilities;

public class MainMethod {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {
            ShelterManagement view = new ShelterManagement();

            new ShelterController(view);

            view.setLocationRelativeTo(null);
            view.setVisible(true);
        });
    }
}