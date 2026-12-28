/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package controller;

import dao.UserDAO;
import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.*;
import model.PasswordUtil;
import model.User;

public class SignInController {

    private final JFrame view;
    private final Supplier<JFrame> signUpPage;
    private final Supplier<JFrame> forgotPage;
    private final Consumer<User> onSuccess;
    private final UserDAO userDAO = new UserDAO();

    private JTextField emailField;
    private JPasswordField passwordField;
    private JToggleButton eyeButton;
    private JButton signInButton, forgotButton, signUpButton;
    private char defaultEcho;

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

        for (Component c : all) {
            if (c instanceof JPasswordField && passwordField == null) {
                passwordField = (JPasswordField) c;
            } else if (c instanceof JTextField && !(c instanceof JPasswordField) && emailField == null) {
                emailField = (JTextField) c;
            } else if (c instanceof JToggleButton && eyeButton == null) {
                eyeButton = (JToggleButton) c;
            } else if (c instanceof JButton) {
                String t = ((JButton) c).getText().trim().toLowerCase();
                if (t.contains("sign in")) signInButton = (JButton) c;
                else if (t.contains("sign up")) signUpButton = (JButton) c;
                else if (t.contains("forget") || t.contains("forgot")) forgotButton = (JButton) c;
            }
        }

        defaultEcho = passwordField.getEchoChar();
        if (defaultEcho == 0) defaultEcho = '\u2022';

        eyeButton.addActionListener(e ->
            passwordField.setEchoChar(eyeButton.isSelected() ? (char) 0 : defaultEcho));

        signInButton.addActionListener(e -> attemptSignIn());
        passwordField.addActionListener(e -> attemptSignIn());
        emailField.addActionListener(e -> passwordField.requestFocusInWindow());
                // Email hint: hide on click, show again if left empty
        // start the text to the right of the envelope icon
        emailField.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 32, 0, 0));

        final String hint = emailField.getText().trim();
        emailField.setText(hint);

        emailField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                if (emailField.getText().equals(hint)) emailField.setText("");
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                if (emailField.getText().trim().isEmpty()) emailField.setText(hint);
            }
        });

        // Stops the email field taking focus (and hiding the hint) at startup
        view.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowOpened(java.awt.event.WindowEvent e) {
                signInButton.requestFocusInWindow();
            }
        });

        forgotButton.addActionListener(e -> open(forgotPage));
        signUpButton.addActionListener(e -> open(signUpPage));

        for (AbstractButton b : new AbstractButton[]{eyeButton, forgotButton, signUpButton}) {
            b.setCursor(new Cursor(Cursor.HAND_CURSOR));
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
        final String email = emailField.getText().trim();
        final char[] password = passwordField.getPassword();

        if (email.isEmpty() || password.length == 0) {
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
                User u = userDAO.findByEmail(email);
                return (u != null && PasswordUtil.verify(password, u.getPasswordHash())) ? u : null;
            }
            @Override protected void done() {
                signInButton.setEnabled(true);
                Arrays.fill(password, '\0');
                try {
                    User user = get();
                    if (user == null) {
                        error("Invalid email or password.");
                        passwordField.setText("");
                    } else {
                        onSuccess.accept(user);
                    }
                } catch (Exception ex) {
                    error("Cannot reach the database. Please try again.");
                    ex.printStackTrace();
                }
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