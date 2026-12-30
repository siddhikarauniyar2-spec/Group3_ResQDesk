package group_test_main;

import controller.ReportController;
import view.Report_Nawaraj;

/** Opens Reports alone: right-click this file and choose Run File. */
public class ReportMain {

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(() -> {
            new ReportController(new Report_Nawaraj()).open();
        });
    }
}
