/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package controller;

import dao.UserDAO;
import model.PasswordUtil;
import model.Role;
import model.User;

public class AuthController {
    private static User currentUser;          // the logged-in user, available to every screen
    private final UserDAO dao = new UserDAO();

    public User login(String email, char[] password) {
        if (email == null || email.trim().isEmpty() || password == null || password.length == 0)
            throw new IllegalArgumentException("Please enter your email and password.");

        User user = dao.findByEmail(email);
        // Same message for "unknown email" and "wrong password" so attackers can't tell which was wrong.
        if (user == null || !PasswordUtil.verify(password, user.getPasswordHash()))
            throw new IllegalArgumentException("Invalid email or password.");

        currentUser = user;
        return user;
    }

    public User register(String fullName, String email, char[] password, Role role) {
        if (password == null || password.length < 6)
            throw new IllegalArgumentException("Password must be at least 6 characters.");
        User user = new User(0, fullName, email, PasswordUtil.hash(password), role);
        return dao.add(user);
    }

    public static User getCurrentUser() { return currentUser; }
    public static void logout() { currentUser = null; }
}