package group_test_main;

import view.Report_Nawaraj;

public class MainMethod {

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(() -> {
            new Report_Nawaraj().setVisible(true);
        });
    }
}
