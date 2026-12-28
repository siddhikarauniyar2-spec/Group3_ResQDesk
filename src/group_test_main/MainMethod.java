package group_test_main;

import controller.AidRequestsController;
import view.AidRequestManagement;
import javax.swing.SwingUtilities;

public class MainMethod {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {
            AidRequestManagement view = new AidRequestManagement();

            new AidRequestsController(view);

            view.setLocationRelativeTo(null);
            view.setVisible(true);
        });
    }
}