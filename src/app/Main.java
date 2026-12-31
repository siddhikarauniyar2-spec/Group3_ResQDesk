/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package app;

import controller.SignInController;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import view.SignIn;

public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::showSignIn);
    }

    public static void showSignIn() {
        SignIn view = new SignIn();
        new SignInController(
                view,
                () -> null,   // later: () -> new SignUp()
                () -> null,   // later: () -> new ForgotPassword()
                user -> JOptionPane.showMessageDialog(view,
                        "Correct password. Login successful!",
                        "Sign in", JOptionPane.INFORMATION_MESSAGE)
        ).init();
        view.setLocationRelativeTo(null);
        view.setVisible(true);
    }
}