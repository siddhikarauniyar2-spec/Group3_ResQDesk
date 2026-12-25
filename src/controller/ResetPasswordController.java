package controller;

import dao.ResetPasswordDAO;
import dao.ForgotPasswordDAO;
import database.EmailSender;
import java.awt.Cursor;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDateTime;
import java.util.UUID;
import javax.swing.ImageIcon;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import model.ForgotPasswordData;
import view.ResetPassword;

public class ResetPasswordController {

    private final ResetPassword view;
    private final ResetPasswordDAO resetPasswordDAO;
    private final ForgotPasswordDAO forgotPasswordDAO;

    private final String email;

    private final char newPasswordEchoChar;
    private final char confirmPasswordEchoChar;

    private boolean newPasswordVisible = false;
    private boolean confirmPasswordVisible = false;

    private Timer resendTimer;
    private int resendSeconds = 60;

    public ResetPasswordController(
            ResetPassword view,
            ResetPasswordDAO resetPasswordDAO,
            String email) {

        this.view = view;
        this.resetPasswordDAO = resetPasswordDAO;
        this.email = email;

        this.forgotPasswordDAO = new ForgotPasswordDAO();

        newPasswordEchoChar =
                view.getNewPasswordField().getEchoChar();

        confirmPasswordEchoChar =
                view.getConfirmPasswordField().getEchoChar();

        setupListeners();
        setupPasswordVisibility();
        startResendCooldown();
    }

    private void setupListeners() {

        view.getResetPasswordButton().addActionListener(
                (ActionEvent e) -> resetPassword()
        );

        view.getResendCodeButton().addActionListener(
                e -> resendVerificationCode()
        );

        view.getBackToSignInButton().addActionListener(
                (ActionEvent e) -> {
                    if (resendTimer != null) {
                        resendTimer.stop();
                    }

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

    // 60-second resend cooldown
    private void startResendCooldown() {

        javax.swing.JButton button = view.getResendCodeButton();

        resendSeconds = 60;

        button.setEnabled(false);
        button.setText("Resend (" + resendSeconds + "s)");

        if (resendTimer != null && resendTimer.isRunning()) {
            resendTimer.stop();
        }

        resendTimer = new Timer(1000, e -> {

            resendSeconds--;

            if (resendSeconds > 0) {
                button.setText("Resend (" + resendSeconds + "s)");
            } else {
                resendTimer.stop();
                button.setEnabled(true);
                button.setText("Resend Code");
            }
        });

        resendTimer.start();
    }

    // Sends a new verification code
    private void resendVerificationCode() {

        if (email == null || email.trim().isEmpty()) {

            JOptionPane.showMessageDialog(
                    view,
                    "Email information is missing. Please start again.",
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        javax.swing.JButton button = view.getResendCodeButton();

        button.setEnabled(false);
        button.setText("Sending...");

        new SwingWorker<Boolean, Void>() {

            @Override
            protected Boolean doInBackground() throws Exception {

                String token = UUID.randomUUID().toString();

                ForgotPasswordData data = new ForgotPasswordData(
                        email,
                        token,
                        LocalDateTime.now().plusMinutes(15)
                );

                if (!forgotPasswordDAO.saveToken(data)) {
                    return false;
                }

                EmailSender.sendResetEmail(email, token);

                return true;
            }

            @Override
            protected void done() {

                try {

                    if (get()) {

                        JOptionPane.showMessageDialog(
                                view,
                                "A new verification code has been sent "
                                + "to your email.",
                                "Code Sent",
                                JOptionPane.INFORMATION_MESSAGE
                        );

                        startResendCooldown();

                    } else {

                        button.setEnabled(true);
                        button.setText("Resend Code");

                        JOptionPane.showMessageDialog(
                                view,
                                "Could not generate a new code. "
                                + "Please try again.",
                                "Error",
                                JOptionPane.ERROR_MESSAGE
                        );
                    }

                } catch (Exception ex) {

                    ex.printStackTrace();

                    button.setEnabled(true);
                    button.setText("Resend Code");

                    JOptionPane.showMessageDialog(
                            view,
                            "Could not send the verification code. "
                            + "Please check your connection and try again.",
                            "Email Error",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }

        }.execute();
    }

    // Reset password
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

                if (resendTimer != null) {
                    resendTimer.stop();
                }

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
