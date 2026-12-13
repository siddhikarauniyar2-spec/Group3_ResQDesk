package group_test_main;

import view.Register;

public class MainMethod {

    public static void main(String[] args) {

        java.awt.EventQueue.invokeLater(() -> {
            new Register().setVisible(true);
        });
    }
}

//package group_test_main;
//
//import controller.ForgotPasswordController;
//import dao.PasswordResetDAO;
//import view.ForgotPassword;
//
//public class MainMethod {
//
//    public static void main(String[] args) {
//
//        // ---- existing code (comment out while testing) ----
//        // java.awt.EventQueue.invokeLater(() -> new Register().setVisible(true));
//
//        // ---- Forgot Password test ----
//        java.awt.EventQueue.invokeLater(() -> {
//            ForgotPassword view = new ForgotPassword();
//            new ForgotPasswordController(view, new PasswordResetDAO());
//            view.setVisible(true);
//        });
//    }
//}
