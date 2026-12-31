package controller;

import dao.UserDAO;
import model.UserData;
import view.Register;

import javax.swing.ImageIcon;
import javax.swing.JOptionPane;
import javax.swing.ButtonGroup;
import javax.swing.JToggleButton;
import javax.swing.JComponent;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicToggleButtonUI;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.net.URL;

public class RegisterController {

    private final Register view;
    private final UserDAO userDAO;

    private String selectedRole = "Citizen";

    private boolean passwordVisible = false;
    private boolean confirmPasswordVisible = false;

    private final char passwordEchoChar;
    private final char confirmPasswordEchoChar;

    private final Color GREEN = new Color(0x18, 0x5E, 0x3C);
    private final Color WHITE = Color.WHITE;
    private final Color TEXT_COLOR = new Color(0x24, 0x35, 0x2D);

    public RegisterController(Register view, UserDAO userDAO) {

        this.view = view;
        this.userDAO = userDAO;

        passwordEchoChar = view.getTxtPassword().getEchoChar();
        confirmPasswordEchoChar =
                view.getTxtConfirmPassword().getEchoChar();

        setupListeners();
        setupRoleButtons();
        setupTextColors();

        view.getBtnSignIn().addActionListener(e -> {
            view.dispose();
            app.Main.showSignIn();
        });
    }

    // BUTTON LISTENERS

    private void setupListeners() {

        view.getBtnSignUp().addActionListener(e -> register());

        view.getBtnCitizen().addActionListener(e -> selectCitizen());

        view.getBtnVolunteer().addActionListener(e -> selectVolunteer());

        view.getBtnShowPassword().addActionListener(
                e -> togglePassword()
        );

        view.getBtnShowConfirmPassword().addActionListener(
                e -> toggleConfirmPassword()
        );
    }

    // TEXT FIELD COLORS

    private void setupTextColors() {

        view.getTxtFullName().setForeground(TEXT_COLOR);
        view.getTxtEmail().setForeground(TEXT_COLOR);
        view.getTxtPassword().setForeground(TEXT_COLOR);
        view.getTxtConfirmPassword().setForeground(TEXT_COLOR);
    }

    // ROLE BUTTON DESIGN

    private void setupRoleButtons() {

        ButtonGroup roleGroup = new ButtonGroup();

        roleGroup.add(view.getBtnCitizen());
        roleGroup.add(view.getBtnVolunteer());

        styleRoleButton(view.getBtnCitizen());
        styleRoleButton(view.getBtnVolunteer());

        view.getBtnCitizen().setSelected(true);

        selectedRole = "Citizen";

        updateRoleButtonStyles();
    }

    private void styleRoleButton(JToggleButton button) {

        button.setUI(new RoundedToggleButtonUI());

        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(false);

        button.setBorder(new EmptyBorder(6, 16, 6, 16));
    }

    private void updateRoleButtonStyles() {

        if (view.getBtnCitizen().isSelected()) {

            view.getBtnCitizen().setBackground(GREEN);
            view.getBtnCitizen().setForeground(WHITE);

            view.getBtnVolunteer().setBackground(WHITE);
            view.getBtnVolunteer().setForeground(GREEN);

        } else {

            view.getBtnVolunteer().setBackground(GREEN);
            view.getBtnVolunteer().setForeground(WHITE);

            view.getBtnCitizen().setBackground(WHITE);
            view.getBtnCitizen().setForeground(GREEN);
        }

        view.getBtnCitizen().repaint();
        view.getBtnVolunteer().repaint();
    }

    // ROLE SELECTION

    public void selectCitizen() {

        selectedRole = "Citizen";

        view.getBtnCitizen().setSelected(true);

        updateRoleButtonStyles();
    }

    public void selectVolunteer() {

        selectedRole = "Volunteer";

        view.getBtnVolunteer().setSelected(true);

        updateRoleButtonStyles();
    }

    // PASSWORD VISIBILITY

    public void togglePassword() {

        passwordVisible = !passwordVisible;

        view.getTxtPassword().setEchoChar(
                passwordVisible ? (char) 0 : passwordEchoChar
        );

        updatePasswordIcon(
                view.getBtnShowPassword(),
                passwordVisible
        );
    }

    public void toggleConfirmPassword() {

        confirmPasswordVisible = !confirmPasswordVisible;

        view.getTxtConfirmPassword().setEchoChar(
                confirmPasswordVisible ? (char) 0 : confirmPasswordEchoChar
        );

        updatePasswordIcon(
                view.getBtnShowConfirmPassword(),
                confirmPasswordVisible
        );
    }

    private void updatePasswordIcon(
            javax.swing.JButton button,
            boolean visible) {

        String path = visible
                ? "/images/eye-off_icon.png"
                : "/images/eye_icon.png";

        URL resource = getClass().getResource(path);

        if (resource != null) {
            button.setIcon(new ImageIcon(resource));
        }
    }

    // EMAIL VALIDATION

    private boolean isValidEmail(String email) {

        String emailPattern =
                "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

        return email.matches(emailPattern);
    }

    // PASSWORD STRENGTH VALIDATION

    private boolean isStrongPassword(String password) {

        if (password.length() < 8) {
            return false;
        }

        boolean hasUppercase = false;
        boolean hasLowercase = false;
        boolean hasNumber = false;

        for (char c : password.toCharArray()) {

            if (Character.isUpperCase(c)) {
                hasUppercase = true;
            }

            if (Character.isLowerCase(c)) {
                hasLowercase = true;
            }

            if (Character.isDigit(c)) {
                hasNumber = true;
            }
        }

        return hasUppercase && hasLowercase && hasNumber;
    }

    // REGISTRATION

    public void register() {

        String name = view.getTxtFullName().getText().trim();

        String email = view.getTxtEmail().getText().trim();

        String password =
                new String(view.getTxtPassword().getPassword());

        String confirmPassword =
                new String(view.getTxtConfirmPassword().getPassword());

        // Check empty fields

        if (name.isEmpty() || email.isEmpty()
                || password.isEmpty() || confirmPassword.isEmpty()) {

            JOptionPane.showMessageDialog(
                    view,
                    "Please fill in all fields."
            );

            return;
        }

        // Check email format

        if (!isValidEmail(email)) {

            JOptionPane.showMessageDialog(
                    view,
                    "Please enter a valid email address."
            );

            view.getTxtEmail().requestFocus();

            return;
        }

        // Check whether passwords match FIRST

        if (!password.equals(confirmPassword)) {

            JOptionPane.showMessageDialog(
                    view,
                    "Password and Confirm Password do not match!"
            );

            view.getTxtConfirmPassword().requestFocus();

            return;
        }

        // Check password strength SECOND

        if (!isStrongPassword(password)) {

            JOptionPane.showMessageDialog(
                    view,
                    "Password must contain at least 8 characters, "
                    + "including an uppercase letter, a lowercase letter "
                    + "and a number."
            );

            view.getTxtPassword().requestFocus();

            return;
        }

        // Create user

        UserData user = new UserData();

        user.setName(name);
        user.setEmail(email);
        user.setPassword(password);
        user.setRole(selectedRole);

        // Save user to database

        UserDAO.RegistrationResult result =
                userDAO.registerUser(user);

        if (result == UserDAO.RegistrationResult.SUCCESS) {

            JOptionPane.showMessageDialog(
                    view,
                    "Registration successful!"
            );

            view.dispose();
            app.Main.showSignIn();

        } else if (result ==
                UserDAO.RegistrationResult.DUPLICATE_EMAIL) {

            JOptionPane.showMessageDialog(
                    view,
                    "This email is already registered!"
            );

        } else {

            JOptionPane.showMessageDialog(
                    view,
                    "Registration failed. Please try again."
            );
        }
    }

    // ROUNDED BUTTON UI

    private static class RoundedToggleButtonUI
            extends BasicToggleButtonUI {

        @Override
        public void paint(Graphics graphics, JComponent component) {

            Graphics2D g2 = (Graphics2D) graphics.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            g2.setColor(component.getBackground());

            g2.fillRoundRect(
                    0,
                    0,
                    component.getWidth(),
                    component.getHeight(),
                    30,
                    30
            );

            g2.dispose();

            super.paint(graphics, component);
        }
    }
}
