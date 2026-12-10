/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dao;

import database.DatabaseConnection;
import database.MySqlConnection;
import java.sql.*;
import model.Role;
import model.User;

public class UserDAO {
    private final DatabaseConnection db = new MySqlConnection();

    private Connection connect() {
        Connection c = db.openConnection();
        if (c == null) throw new RuntimeException("Could not connect to the database.");
        return c;
    }

    public User findByEmail(String email) {
        String sql = "SELECT id, full_name, email, password_hash, role FROM users WHERE email = ?";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, email.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return new User(rs.getInt("id"), rs.getString("full_name"), rs.getString("email"),
                        rs.getString("password_hash"), Role.valueOf(rs.getString("role")));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database error while looking up user.", e);
        }
    }

    public User add(User u) {
        String sql = "INSERT INTO users (full_name, email, password_hash, role) VALUES (?,?,?,?)";
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getFullName());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getPasswordHash());
            ps.setString(4, u.getRole().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) u.setId(keys.getInt(1));
            }
            return u;
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalArgumentException("An account with this email already exists.");
        } catch (SQLException e) {
            throw new RuntimeException("Database error while creating user.", e);
        }
    }
}