package dao;

import database.DatabaseConnection;
import database.MySqlConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import model.ForgotPasswordData;

public class ForgotPasswordDAO {

    private final DatabaseConnection db = new MySqlConnection();

    // Checks whether this email is registered
    public boolean emailExists(String email) {
        String sql = "SELECT 1 FROM users WHERE email = ?";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // Saves the reset token for the email
    public boolean saveToken(ForgotPasswordData data) {
        String sql = "INSERT INTO password_resets (email, token, expiry, used) VALUES (?, ?, ?, ?)";
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, data.getEmail());
            ps.setString(2, data.getToken());
            ps.setTimestamp(3, Timestamp.valueOf(data.getExpiry()));
            ps.setBoolean(4, data.isUsed());
            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}