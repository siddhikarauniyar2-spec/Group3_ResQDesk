/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package app;

import controller.CitizenScreens;
import controller.SignInController;
import controller.VolunteerScreens;
import dao.CitizenHomeDao;
import dao.CitizenHomeDaoImpl;
import database.MySqlConnection;
import java.sql.SQLException;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import model.Role;
import model.User;
import view.ForgotPassword;
import view.Register;
import view.SignIn;

public class Main {

    public static void main(String[] args) {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {
            // The normal look and feel is used.
        }
        SwingUtilities.invokeLater(Main::showSignIn);
    }

    public static void showSignIn() {
        SignIn view = new SignIn();
        new SignInController(
                view,
                () -> new Register(),
                () -> new ForgotPassword(),
                user -> openHome(view, user)
        ).init();
        view.setLocationRelativeTo(null);
        view.setVisible(true);
    }

    /** Citizens and volunteers have their own separate screens. */
    private static void openHome(SignIn view, User user) {
        if (user.getRole() == Role.CITIZEN) {
            openCitizenHome(view, user);
        } else if (user.getRole() == Role.VOLUNTEER) {
            new VolunteerScreens(user.getId(), Main::showSignIn).openHome();
            view.dispose();
        } else {
            JOptionPane.showMessageDialog(view,
                    "The coordinator screens are not connected yet.",
                    "Sign in", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private static void openCitizenHome(SignIn view, User user) {
        try {
            CitizenHomeDao dao = new CitizenHomeDaoImpl(new MySqlConnection());
            int citizenId = dao.findOrAddCitizen(user);
            new CitizenScreens(dao, citizenId, Main::showSignIn).openHome();
            view.dispose();
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(view,
                    "Could not open Citizen Home. Please check that MySQL is running.",
                    "Sign in", JOptionPane.ERROR_MESSAGE);
        }
    }
}
