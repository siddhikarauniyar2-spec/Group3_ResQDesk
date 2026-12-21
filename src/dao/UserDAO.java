/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dao;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import model.PasswordUtil;
import model.Role;
import model.User;

public class UserDAO {

    private static final Map<String, User> USERS = new HashMap<>();

    static {
        USERS.put("test@resqdesk.com", new User(1, "Test User", "test@resqdesk.com",
                PasswordUtil.hash("Test@123".toCharArray()), Role.ADMIN));
    }

    public User findByEmail(String email) throws SQLException {
        return USERS.get(email.trim().toLowerCase());
    }

    public void create(String fullName, String email, String passwordHash, Role role) throws SQLException {
        String key = email.trim().toLowerCase();
        USERS.put(key, new User(USERS.size() + 1, fullName, key, passwordHash, role));
    }
}