package group_test_main;

import controller.ReportController;
import view.Report_Nawaraj;

public class MainMethod {

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(() -> {
            new ReportController(new Report_Nawaraj()).open();
        });
    }
}
