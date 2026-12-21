/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package controller;

import dao.UserDAO;
import java.sql.SQLException;
import model.PasswordUtil;
import model.Role;
import model.User;

public class AuthController {

    private static User currentUser;   // the logged-in user, available to every screen
    private final UserDAO dao = new UserDAO();

    public User login(String email, char[] password) {
        if (email == null || email.trim().isEmpty() || password == null || password.length == 0) {
            throw new IllegalArgumentException("Please enter your email and password.");
        }

        try {
            User user = dao.findByEmail(email);

            // Same message for "unknown email" and "wrong password"
            if (user == null || !PasswordUtil.verify(password, user.getPasswordHash())) {
                throw new IllegalArgumentException("Invalid email or password.");
            }

            currentUser = user;
            return user;
        } catch (SQLException e) {
            throw new RuntimeException("Could not connect to the database.", e);
        }
    }

    public User register(String fullName, String email, char[] password, Role role) {
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter your full name.");
        }
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter your email.");
        }
        if (password == null || password.length < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters.");
        }

        try {
            if (dao.findByEmail(email) != null) {
                throw new IllegalArgumentException("This email is already registered.");
            }
            dao.create(fullName.trim(), email, PasswordUtil.hash(password), role);
            return dao.findByEmail(email);
        } catch (SQLException e) {
            throw new RuntimeException("Could not save the user.", e);
        }
    }

    public static User getCurrentUser() { return currentUser; }

    public static void logout() { currentUser = null; }
}