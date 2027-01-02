package dao;

import database.DatabaseConnection;
import database.MySqlConnection;
import model.User;
import model.UserData;
import model.Role;
import model.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.SQLIntegrityConstraintViolationException;

public class UserDAO {

    private final DatabaseConnection dbConnection;

    public UserDAO() {
        dbConnection = new MySqlConnection();
    }

    public enum RegistrationResult {
        SUCCESS, DUPLICATE_EMAIL, FAILED
    }

    public RegistrationResult registerUser(UserData user) {
        String sql = "INSERT INTO users (name, email, password, role) VALUES (?, ?, ?, ?)";

        try (Connection con = dbConnection.openConnection()) {
            if (con == null) return RegistrationResult.FAILED;

            try (PreparedStatement pst = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                pst.setString(1, user.getName());
                pst.setString(2, user.getEmail().trim().toLowerCase());
                pst.setString(3, PasswordUtil.hash(user.getPassword().toCharArray()));
                pst.setString(4, user.getRole().trim().toUpperCase());

                if (pst.executeUpdate() == 0) return RegistrationResult.FAILED;

                try (ResultSet keys = pst.getGeneratedKeys()) {
                    if (keys.next()) {
                        user.setId(keys.getInt(1));
                        return RegistrationResult.SUCCESS;
                    }
                }
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            return RegistrationResult.DUPLICATE_EMAIL;
        } catch (SQLException e) {
            if ("23000".equals(e.getSQLState())) {
                return RegistrationResult.DUPLICATE_EMAIL;
            }
            e.printStackTrace();
        }
        return RegistrationResult.FAILED;
    }

    public User findByEmail(String email) {
        String sql = "SELECT id, name, email, password, role FROM users WHERE email = ?";

        try (Connection con = dbConnection.openConnection()) {
            if (con == null) throw new RuntimeException("Could not connect to database.");

            try (PreparedStatement pst = con.prepareStatement(sql)) {
                pst.setString(1, email.trim().toLowerCase());

                try (ResultSet rs = pst.executeQuery()) {
                    if (!rs.next()) return null;

                    return new User(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("email"),
                        rs.getString("password"),
                        Role.valueOf(rs.getString("role").trim().toUpperCase())
                    );
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database error while looking up user.", e);
        }
    }

    public User add(User user) {
        String sql = "INSERT INTO users (name, email, password, role) VALUES (?, ?, ?, ?)";

        try (Connection con = dbConnection.openConnection()) {
            if (con == null) throw new RuntimeException("Could not connect to database.");

            try (PreparedStatement pst = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                pst.setString(1, user.getFullName());
                pst.setString(2, user.getEmail());
                pst.setString(3, user.getPasswordHash());
                pst.setString(4, user.getRole().name());
                pst.executeUpdate();

                try (ResultSet keys = pst.getGeneratedKeys()) {
                    if (keys.next()) user.setId(keys.getInt(1));
                }
                return user;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database error while creating user.", e);
        }
    }
}
