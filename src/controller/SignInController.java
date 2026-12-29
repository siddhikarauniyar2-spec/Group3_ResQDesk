/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package controller;

import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.*;
import model.User;

public class SignInController {

    private final JFrame view;
    private final Supplier<JFrame> signUpPage;
    private final Supplier<JFrame> forgotPage;
    private final Consumer<User> onSuccess;
    private final AuthController auth = new AuthController();

    private JTextField emailField;
    private JPasswordField passwordField;
    private JToggleButton eyeButton;
    private JButton signInButton, forgotButton, signUpButton;
    private char defaultEcho;
    private String emailHint = "";

    public SignInController(JFrame view, Supplier<JFrame> signUpPage,
                            Supplier<JFrame> forgotPage, Consumer<User> onSuccess) {
        this.view = view;
        this.signUpPage = signUpPage;
        this.forgotPage = forgotPage;
        this.onSuccess = onSuccess;
    }

    public void init() {
        List<Component> all = new ArrayList<>();
        collect(view, all);
        findComponents(all);

        if (emailField == null || passwordField == null || signInButton == null) {
            error("The email field, password field or Sign in button was not found.");
            return;
        }

        setupEmailHint(all);
        setupEye();

        signInButton.addActionListener(e -> attemptSignIn());
        passwordField.addActionListener(e -> attemptSignIn());
        emailField.addActionListener(e -> passwordField.requestFocusInWindow());

        if (forgotButton != null) forgotButton.addActionListener(e -> open(forgotPage));
        if (signUpButton != null) signUpButton.addActionListener(e -> open(signUpPage));

        for (AbstractButton b : new AbstractButton[]{signInButton, eyeButton, forgotButton, signUpButton}) {
            if (b != null) b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        }
    }

    private void findComponents(List<Component> all) {
        for (Component c : all) {
            if (c instanceof JPasswordField) {
                if (passwordField == null) passwordField = (JPasswordField) c;
            } else if (c instanceof JTextField) {
                if (emailField == null) emailField = (JTextField) c;
            } else if (c instanceof JToggleButton && !(c instanceof JCheckBox)
                    && !(c instanceof JRadioButton)) {
                if (eyeButton == null) eyeButton = (JToggleButton) c;
            } else if (c instanceof JButton) {
                JButton b = (JButton) c;
                String t = b.getText() == null ? "" : b.getText().trim().toLowerCase();
                if (t.contains("sign in")) signInButton = b;
                else if (t.contains("sign up")) signUpButton = b;
                else if (t.contains("forget") || t.contains("forgot")) forgotButton = b;
            }
        }
    }

    private void setupEmailHint(List<Component> all) {
        // start the text to the right of the envelope icon
        emailField.setBorder(BorderFactory.createEmptyBorder(0, 32, 0, 0));

        emailHint = emailField.getText().trim();
        emailField.setText(emailHint);

        emailField.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) {
                if (emailField.getText().equals(emailHint)) emailField.setText("");
            }
            @Override public void focusLost(FocusEvent e) {
                if (emailField.getText().trim().isEmpty()) emailField.setText(emailHint);
            }
        });

        // clicking empty space takes the cursor out of the field, so the hint returns
        Container content = view.getContentPane();
        content.setFocusable(true);
        for (Component c : all) {
            if (c instanceof JPanel) {
                c.addMouseListener(new MouseAdapter() {
                    @Override public void mousePressed(MouseEvent e) {
                        content.requestFocusInWindow();
                    }
                });
            }
        }

        // don't start with the cursor in the email field
        view.addWindowListener(new WindowAdapter() {
            @Override public void windowOpened(WindowEvent e) {
                signInButton.requestFocusInWindow();
            }
        });
    }

    private void setupEye() {
        defaultEcho = passwordField.getEchoChar();
        if (defaultEcho == 0) defaultEcho = '\u2022';
        if (eyeButton != null) {
            eyeButton.addActionListener(e ->
                    passwordField.setEchoChar(eyeButton.isSelected() ? (char) 0 : defaultEcho));
        }
    }

    private void open(Supplier<JFrame> page) {
        JFrame next = page.get();
        if (next == null) {
            JOptionPane.showMessageDialog(view, "This page is coming soon.");
            return;
        }
        next.setLocationRelativeTo(view);
        next.setVisible(true);
        view.dispose();
    }

    private void attemptSignIn() {
        if (!signInButton.isEnabled()) return;   // already signing in

        final String email = emailField.getText().trim();
        final char[] password = passwordField.getPassword();

        if (email.isEmpty() || email.equals(emailHint) || password.length == 0) {
            error("Please enter your email and password.");
            return;
        }
        if (!email.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) {
            error("Please enter a valid email address.");
            return;
        }

        signInButton.setEnabled(false);
        new SwingWorker<User, Void>() {
            @Override protected User doInBackground() throws Exception {
                return auth.login(email, password);   // also saves the session
            }

            @Override protected void done() {
                signInButton.setEnabled(true);
                Arrays.fill(password, '\0');
                User user;
                try {
                    user = get();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (ExecutionException ex) {
                    if (ex.getCause() instanceof IllegalArgumentException) {
                        error(ex.getCause().getMessage());
                        passwordField.setText("");
                    } else {
                        error("Sign in failed. Please check that MySQL is running.");
                        ex.printStackTrace();
                    }
                    return;
                }
                if (user == null) {
                    error("Invalid email or password.");
                    passwordField.setText("");
                    return;
                }
                onSuccess.accept(user);
            }
        }.execute();
    }

    private void error(String msg) {
        JOptionPane.showMessageDialog(view, msg, "Sign in", JOptionPane.ERROR_MESSAGE);
    }

    private static void collect(Container parent, List<Component> out) {
        for (Component c : parent.getComponents()) {
            out.add(c);
            if (c instanceof Container) collect((Container) c, out);
        }
    }
}