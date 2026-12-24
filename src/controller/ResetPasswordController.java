package controller;

import dao.ResetPasswordDAO;
import java.awt.Cursor;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.ImageIcon;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import view.ResetPassword;

public class ResetPasswordController {

    private final ResetPassword view;
    private final ResetPasswordDAO resetPasswordDAO;

    private final char newPasswordEchoChar;
    private final char confirmPasswordEchoChar;

    private boolean newPasswordVisible = false;
    private boolean confirmPasswordVisible = false;

    public ResetPasswordController(
            ResetPassword view,
            ResetPasswordDAO resetPasswordDAO) {

        this.view = view;
        this.resetPasswordDAO = resetPasswordDAO;

        newPasswordEchoChar =
                view.getNewPasswordField().getEchoChar();

        confirmPasswordEchoChar =
                view.getConfirmPasswordField().getEchoChar();

        setupListeners();
        setupPasswordVisibility();
    }

    private void setupListeners() {

        view.getResetPasswordButton().addActionListener(
                (ActionEvent e) -> resetPassword()
        );

        view.getBackToSignInButton().addActionListener(
                (ActionEvent e) -> {
                    view.dispose();
                    new view.Register().setVisible(true);
                }
        );
    }

    private void setupPasswordVisibility() {

        view.getEyeIcon().setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        );

        view.getEyeIcon1().setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        );

        view.getEyeIcon().addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                toggleNewPasswordVisibility();
            }
        });

        view.getEyeIcon1().addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                toggleConfirmPasswordVisibility();
            }
        });
    }

    private void toggleNewPasswordVisibility() {

        JPasswordField field = view.getNewPasswordField();

        newPasswordVisible = !newPasswordVisible;

        field.setEchoChar(
                newPasswordVisible ? (char) 0 : newPasswordEchoChar
        );

        updateEyeIcon(view.getEyeIcon(), newPasswordVisible);
    }

    private void toggleConfirmPasswordVisibility() {

        JPasswordField field = view.getConfirmPasswordField();

        confirmPasswordVisible = !confirmPasswordVisible;

        field.setEchoChar(
                confirmPasswordVisible ? (char) 0 : confirmPasswordEchoChar
        );

        updateEyeIcon(view.getEyeIcon1(), confirmPasswordVisible);
    }

    private void updateEyeIcon(
            javax.swing.JLabel label,
            boolean visible) {

        String iconPath = visible
                ? "/images/eye-off_icon.png"
                : "/images/eye_icon.png";

        java.net.URL iconURL = getClass().getResource(iconPath);

        if (iconURL != null) {
            label.setIcon(new ImageIcon(iconURL));
        }
    }

    private void resetPassword() {

        String token = view.getVerificationCodeField()
                .getText().trim();

        String newPassword = new String(
                view.getNewPasswordField().getPassword()
        );

        String confirmPassword = new String(
                view.getConfirmPasswordField().getPassword()
        );

        if (token.isEmpty() || newPassword.isEmpty()
                || confirmPassword.isEmpty()) {

            JOptionPane.showMessageDialog(
                    view,
                    "Please fill in all fields.",
                    "Missing Information",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        if (!newPassword.equals(confirmPassword)) {

            JOptionPane.showMessageDialog(
                    view,
                    "Passwords do not match.",
                    "Password Error",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        if (newPassword.length() < 8
                || !newPassword.matches(".*[A-Z].*")
                || !newPassword.matches(".*[a-z].*")
                || !newPassword.matches(".*[0-9].*")) {

            JOptionPane.showMessageDialog(
                    view,
                    "Password must contain at least 8 characters, "
                    + "one uppercase letter, one lowercase letter, "
                    + "and one number.",
                    "Weak Password",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        ResetPasswordDAO.ResetResult result =
                resetPasswordDAO.resetPassword(token, newPassword);

        switch (result) {

            case SUCCESS:
                JOptionPane.showMessageDialog(
                        view,
                        "Your password has been reset successfully.",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE
                );

                view.dispose();
                new view.Register().setVisible(true);
                break;

            case INVALID_OR_EXPIRED:
                JOptionPane.showMessageDialog(
                        view,
                        "Invalid or expired verification code. "
                        + "Please request a new code.",
                        "Verification Failed",
                        JOptionPane.ERROR_MESSAGE
                );
                break;

            case ACCOUNT_NOT_FOUND:
                JOptionPane.showMessageDialog(
                        view,
                        "The account associated with this code was not found.",
                        "Account Not Found",
                        JOptionPane.ERROR_MESSAGE
                );
                break;

            case FAILED:
                JOptionPane.showMessageDialog(
                        view,
                        "Unable to reset password. Please try again.",
                        "Error",
                        JOptionPane.ERROR_MESSAGE
                );
                break;
        }
    }
}
