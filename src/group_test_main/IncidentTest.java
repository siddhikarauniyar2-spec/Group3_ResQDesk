
package group_test_main;

import controller.IncidentController;

public class IncidentTest {

    public static void main(String[] args) {

        java.awt.EventQueue.invokeLater(() -> {

            new IncidentController(
                new view.Incident()
            ).open();

        });
    }
}
