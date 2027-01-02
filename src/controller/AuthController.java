package controller;

import dao.UserDAO;
import model.PasswordUtil;
import model.User;

public class AuthController {

    private static User currentUser;
    private final UserDAO dao = new UserDAO();

    public User login(String email, char[] password) {
        if (email == null || email.trim().isEmpty() || password == null || password.length == 0) {
            throw new IllegalArgumentException("Please enter your email and password.");
        }

        User user = dao.findByEmail(email);

        if (user == null || !PasswordUtil.verify(password, user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password.");
        }

        currentUser = user;
        return user;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static void logout() {
        currentUser = null;
    }
}
