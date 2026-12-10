/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package app;

import controller.SignInController;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import view.ForgotPassword;   
import view.SignIn;
import view.SignUp;

public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::showSignIn);
    }

    public static void showSignIn() {
        SignIn view = new SignIn();
        new SignInController(
                view,
                () -> new SignUp(),
                () -> new ForgotPassword(),
                user -> {
                    // Replace with your dashboard: new Dashboard(user).setVisible(true);
                    JOptionPane.showMessageDialog(view,
                            "Welcome, " + user.getFullName() + " (" + user.getRole() + ")");
                }
        ).init();
        view.setLocationRelativeTo(null);
        view.setVisible(true);
    }
}