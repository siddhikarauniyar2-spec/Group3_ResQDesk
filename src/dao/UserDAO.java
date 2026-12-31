HEAD

/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
Rinzin_resource-Management
package dao;

import database.DatabaseConnection;
import database.MySqlConnection;
<<<<<<< HEAD

 HEAD
import model.UserData;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

import org.mindrot.jbcrypt.BCrypt;

public class UserDAO {

    private final DatabaseConnection dbConnection;

    public UserDAO() {
        dbConnection = new MySqlConnection();
    }

    public enum RegistrationResult {
        SUCCESS,
        DUPLICATE_EMAIL,
        FAILED
    }

    public RegistrationResult registerUser(UserData user) {

        String sql = "INSERT INTO users "
                   + "(name, email, password, role) "
                   + "VALUES (?, ?, ?, ?)";

        try (Connection con = dbConnection.openConnection()) {

            if (con == null) {
                return RegistrationResult.FAILED;
            }

            try (PreparedStatement pst = con.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS)) {

                String hashedPassword = BCrypt.hashpw(
                        user.getPassword(),
                        BCrypt.gensalt(12)
                );

                pst.setString(1, user.getName());
                pst.setString(2, user.getEmail());
                pst.setString(3, hashedPassword);
                pst.setString(4, user.getRole());

                int affectedRows = pst.executeUpdate();

                if (affectedRows == 0) {
                    return RegistrationResult.FAILED;
                }

                try (java.sql.ResultSet keys = pst.getGeneratedKeys()) {
                    if (keys.next()) {
                        user.setId(keys.getInt(1));
                    } else {
                        return RegistrationResult.FAILED;
                    }
                }

                return RegistrationResult.SUCCESS;
            }

        } catch (SQLException e) {

            if ("23000".equals(e.getSQLState())
                    && e.getErrorCode() == 1062) {
                return RegistrationResult.DUPLICATE_EMAIL;
            }

            e.printStackTrace();
            return RegistrationResult.FAILED;
        }
    }
}
=======
>>>>>>> da123ba5459fc020a74fa3e36a4140d028dbc320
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
HEAD
        String sql = "SELECT id, name, email, password, role FROM users WHERE email = ?";

        String sql = "SELECT id, full_name, email, password_hash, role FROM users WHERE email = ?";
 da123ba5459fc020a74fa3e36a4140d028dbc320
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, email.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return new User(rs.getInt("id"), rs.getString("name"), rs.getString("email"),
                        rs.getString("password"),
                        Role.valueOf(rs.getString("role").trim().toUpperCase()));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database error while looking up user.", e);
        }
    }

    public User add(User u) {
 HEAD
        String sql = "INSERT INTO users (name, email, password, role) VALUES (?,?,?,?)";

        String sql = "INSERT INTO users (full_name, email, password_hash, role) VALUES (?,?,?,?)";
 da123ba5459fc020a74fa3e36a4140d028dbc320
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
 Rinzin_resource-Management
