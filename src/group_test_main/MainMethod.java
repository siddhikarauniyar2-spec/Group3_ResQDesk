package group_test_main;

import view.Register;

public class MainMethod {

    public static void main(String[] args) {

        java.awt.EventQueue.invokeLater(() -> {
            new Register().setVisible(true);
        });
    }
}

