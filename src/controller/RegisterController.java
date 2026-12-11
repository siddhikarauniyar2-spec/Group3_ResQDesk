
package controller;

import dao.UserDAO;
import model.UserData;
import view.Register;

import javax.swing.JOptionPane;

public class RegisterController {

    private Register view;
    private UserDAO userDAO;

    private String selectedRole = "Citizen";

    private boolean passwordVisible = false;
    private boolean confirmPasswordVisible = false;

    private char passwordEchoChar;
    private char confirmPasswordEchoChar;

    public RegisterController(Register view, UserDAO userDAO) {

        this.view = view;
        this.userDAO = userDAO;

        passwordEchoChar = view.getTxtPassword().getEchoChar();
        confirmPasswordEchoChar =
                view.getTxtConfirmPassword().getEchoChar();
    }

    public void selectCitizen() {
        selectedRole = "Citizen";
    }

    public void selectVolunteer() {
        selectedRole = "Volunteer";
    }

    public void togglePassword() {

        passwordVisible = !passwordVisible;

        view.getTxtPassword().setEchoChar(
                passwordVisible ? (char) 0 : passwordEchoChar
        );
    }

    public void toggleConfirmPassword() {

        confirmPasswordVisible = !confirmPasswordVisible;

        view.getTxtConfirmPassword().setEchoChar(
                confirmPasswordVisible ? (char) 0
                        : confirmPasswordEchoChar
        );
    }

    public void register() {

        String name = view.getTxtFullName().getText().trim();

        String email = view.getTxtEmail().getText().trim();

        String password =
                new String(view.getTxtPassword().getPassword());

        String confirmPassword =
                new String(view.getTxtConfirmPassword().getPassword());

        if (name.isEmpty() || email.isEmpty()
                || password.isEmpty() || confirmPassword.isEmpty()) {

            JOptionPane.showMessageDialog(view,
                    "Please fill in all fields.");

            return;
        }

        if (!password.equals(confirmPassword)) {

            JOptionPane.showMessageDialog(view,
                    "Passwords do not match.");

            return;
        }

        UserData user = new UserData();

        user.setName(name);
        user.setEmail(email);
        user.setPassword(password);
        user.setRole(selectedRole);

        boolean success = userDAO.registerUser(user);

        if (success) {

            JOptionPane.showMessageDialog(view,
                    "Registration successful!");

            view.dispose();

        } else {

            JOptionPane.showMessageDialog(view,
                    "Registration failed. Please check your details.");
        }
    }
}

