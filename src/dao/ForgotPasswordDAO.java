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
    // Saves a new reset token and invalidates previous unused tokens
public boolean saveToken(ForgotPasswordData data) {

    String invalidateSql =
            "UPDATE password_resets SET used = 1 "
            + "WHERE email = ? AND used = 0";

    String insertSql =
            "INSERT INTO password_resets "
            + "(email, token, expiry, used) VALUES (?, ?, ?, ?)";

    try (Connection conn = db.openConnection()) {

        conn.setAutoCommit(false);

        try {
            // Invalidate previous unused codes
            try (PreparedStatement ps =
                    conn.prepareStatement(invalidateSql)) {

                ps.setString(1, data.getEmail());
                ps.executeUpdate();
            }

            // Save the new code
            try (PreparedStatement ps =
                    conn.prepareStatement(insertSql)) {

                ps.setString(1, data.getEmail());
                ps.setString(2, data.getToken());
                ps.setTimestamp(3,
                        Timestamp.valueOf(data.getExpiry()));
                ps.setBoolean(4, data.isUsed());

                ps.executeUpdate();
            }

            conn.commit();
            return true;

        } catch (Exception e) {
            conn.rollback();
            throw e;
        }

    } catch (Exception e) {
        e.printStackTrace();
        return false;
    }
}
}