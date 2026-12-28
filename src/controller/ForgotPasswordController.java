package controller;

import dao.ForgotPasswordDAO;
import database.EmailSender;
import java.time.LocalDateTime;
import java.util.UUID;
import javax.swing.SwingWorker;
import model.ForgotPasswordData;
import view.ForgotPassword;

public class ForgotPasswordController {

    private final ForgotPassword view;
    private final ForgotPasswordDAO dao;

    public ForgotPasswordController(ForgotPassword view, ForgotPasswordDAO dao) {
        this.view = view;
        this.dao = dao;

        this.view.addSendLinkListener(e -> handleSendLink());
        this.view.addBackToSignInListener(e -> handleBackToSignIn());
    }

    private void handleSendLink() {
        String email = view.getEmail();

        // Validation
        if (email.isEmpty()) {
            view.showError("Email required", "Please enter your registered email.");
            return;
        }
        if (!email.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) {
            view.showError("Invalid email", "Please enter a valid email address.");
            return;
        }

        view.setLoading(true);

        // Run database + email work in the background so the window doesn't freeze
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                if (!dao.emailExists(email)) {
                    return "NOT_FOUND";
                }

                String token = UUID.randomUUID().toString();
                ForgotPasswordData data = new ForgotPasswordData(
                        email, token, LocalDateTime.now().plusMinutes(15));

                if (!dao.saveToken(data)) {
                    return "FAILED";
                }

                EmailSender.sendResetEmail(email, token);
                return "OK";
            }

            @Override
            protected void done() {
                view.setLoading(false);
                try {
                    String result = get();
                    switch (result) {
                        case "NOT_FOUND":
                            view.showError("Email not found",
                                    "No account is registered with this email.");
                            break;
                        case "FAILED":
                            view.showError("Something went wrong",
                                    "Could not process your request. Try again.");
                            break;
                        default:
                            view.showSuccess("Verification code sent",
                                    "Enter the code to reset your password.");
                            
                            javax.swing.JOptionPane.showMessageDialog(
                            view,
                            "A verification code has been sent to your email.",
                            "Verification Code Sent",
            javax.swing.JOptionPane.INFORMATION_MESSAGE
    );

    view.dispose();

    new view.ResetPassword(email).setVisible(true);
    break;
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                    view.showError("Something went wrong",
                            "Could not send the email. Check your internet and try again.");
                }
            }
        }.execute();
    }

    private void handleBackToSignIn() {
        view.dispose();
        // TODO: open the Sign In page when your teammate finishes it, e.g.
        // new view.SignIn().setVisible(true);
    }
}
